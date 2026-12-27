package com.walhsys.foldduo

import android.Manifest
import android.app.role.RoleManager
import android.content.pm.PackageManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.os.Bundle as AndroidBundle
import android.app.Activity
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.os.Handler
import android.os.Looper
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import android.view.WindowManager
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.animation.core.StartOffset
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.zIndex
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.hypot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** v15: ONE process-wide Prefs. Settings is now its own activity/task;
 *  sharing this instance means every change made there recomposes the
 *  launcher live (same Compose state), no restart, no stale copy. */
object PrefsStore {
    @Volatile private var instance: Prefs? = null
    fun get(context: Context): Prefs = instance ?: synchronized(this) {
        instance ?: run {
            // v32.1 corruption tolerance: sanitize wrong-typed
            // values first; if construction still throws,
            // quarantine the whole prefs file and start from
            // defaults rather than crash-looping as home app.
            PrefsGuard.sanitize(context)
            try { Prefs(context.applicationContext) }
            catch (e: Throwable) {
                PrefsGuard.quarantinePrefs(context)
                Prefs(context.applicationContext)
            }.also { instance = it }
        } }
    fun reset() { instance = null }
}

@Stable
class Prefs(context: Context) {
    private val appContext = context.applicationContext
    private val sp = context.getSharedPreferences("foldduo", Context.MODE_PRIVATE)
    // v16 setup wizard: a genuinely fresh install (no stored prefs at
    // all) gets the wizard automatically on first start. Existing
    // users are NEVER forced into it — they are marked done here and
    // can re-run it any time from Settings -> About & access.
    // v32.1 first-open wizard: fresh = firstInstall == lastUpdate
    // (guarded; empty-prefs fallback) OR an explicit force flag
    // from a safe-mode settings reset. The notification listener
    // can write prefs before first open, so empty-prefs alone
    // missed fresh installs and first open landed in Search.
    private val freshInstall = run {
        val byTime = try {
            val pi = context.packageManager
                .getPackageInfo(context.packageName, 0)
            pi.firstInstallTime == pi.lastUpdateTime
        } catch (e: Throwable) { false }
        byTime || (try { sp.all.isEmpty() } catch (e: Throwable) { false })
    }
    var setupWizardPending by mutableStateOf(
        (freshInstall || sp.getBoolean("setupWizardForce", false)) &&
            !sp.getBoolean("setupWizardDone", false)); private set
    /** v37 Play compliance: device-learning toggles default ON
     *  in the wizard, but no outside-launcher learning runs
     *  until the wizard (with its prominent disclosure and
     *  turn-off switches) has been completed once. Existing
     *  installs are marked done in init, so their stored
     *  explicit choices keep applying. */
    val learningConsented: Boolean get() = !setupWizardPending
    /** v73 (Barney): re-running the wizard from Settings
     *  stayed on the final step — completeSetupWizard
     *  reset the stored step but not this state var, so
     *  the same process reopened at the end. Restart
     *  explicitly; choices stay prefilled from prefs. */
    fun restartSetupWizard() { updateSetupWizardStep(0) }
    fun completeSetupWizard() {
        setupWizardPending = false
        setupWizardStep = 0
        sp.edit().putBoolean("setupWizardDone", true)
            .putBoolean("setupWizardForce", false)
            .putInt("setupWizardStep", 0).apply()
    }
    // v21: wizard step survives becoming the home app (that relaunch
    // recreated the activity and the wizard refreshed to step 1).
    var setupWizardStep by mutableIntStateOf(
        sp.getInt("setupWizardStep", 0).coerceIn(0, 14)); private set
    fun updateSetupWizardStep(step: Int) {
        setupWizardStep = step.coerceIn(0, 14)
        sp.edit().putInt("setupWizardStep", setupWizardStep).apply()
    }
    init {
        I18nState.applyChoice(
            sp.getString("languageChoiceV58", "system") ?: "system")
        // v215: restore the app-level Reduce motion
        // flag before any animation consults it.
        MotionPolicy.appReducedMotion =
            sp.getBoolean("reduceMotionV215", false)
        Haptics.init(context)
        Haptics.enabled = sp.getBoolean("hapticFeedback", true)
        Haptics.intensity = sp.getString("hapticIntensity", "medium") ?: "medium"
        if (!freshInstall && !sp.contains("setupWizardDone"))
            sp.edit().putBoolean("setupWizardDone", true).apply()
        // v16 appearance migration: Barney found the dock/Library had
        // gone dark without him setting it (v15 made surfaces more
        // opaque). There was no record of an explicit choice before
        // v16, so unless one is recorded from now on, reset to the
        // original translucent Boo(k) Dark with darkness 0. Choosing a
        // scheme or moving the slider records an explicit choice and
        // is respected from then on.
        if (!sp.getBoolean("appearanceExplicitV16", false))
            sp.edit().putString("colourSchemeV10", "duo")
                .putFloat("elementDarkness", 0f).apply()
        // v70 (Barney): Light Clear fixed variants replaced
        // by the background tint slider. Anyone who picked
        // one (v69 only) lands on the base scheme with
        // tint 0 = clear, exactly what they chose.
        when (sp.getString("colourSchemeV10", "duo")) {
            "lightclear" -> sp.edit()
                .putString("colourSchemeV10", "light")
                .putFloat("backgroundTintV70", 0f).apply()
            "glasslightclear" -> sp.edit()
                .putString("colourSchemeV10", "glasslight")
                .putFloat("backgroundTintV70", 0f).apply()
        }
    }
    var bookMode by mutableStateOf(sp.getBoolean("bookMode", true)); private set
    var dockOnRight by mutableStateOf(sp.getBoolean("dockOnRight", true)); private set
    // v13: dock position Left / Right / Bottom (cover + inner landscape;
    // inner portrait is always bottom). Migrates from the old side boolean.
    var dockPosition by mutableStateOf(
        sp.getString("dockPosition", null)
            ?: if (sp.getBoolean("dockOnRight", true)) "right" else "left"); private set
    // v13: logical page the user was on, so rotating/folding stays put.
    var lastLogicalPage by mutableStateOf(sp.getInt("lastLogicalPage", 0)); private set
    var islandOn by mutableStateOf(sp.getBoolean("islandOn", true)); private set
    // v35 (Barney): capsule over other apps is an option,
    // DEFAULT ON. New key so existing installs (which stored
    // the old default-off) get the new default; his explicit
    // choice in Settings/wizard is respected from then on.
    // Still needs display-over-apps permission to draw.
    var islandOverlay by mutableStateOf(
        sp.getBoolean("islandOverlayV35", true)); private set
    fun updateIslandOverlay(v: Boolean) { islandOverlay = v
        sp.edit().putBoolean("islandOverlayV35", v).apply() }
    // v29 (Barney): capsule pops up minimised only by default;
    // auto-extend opt-in. Mirrored into IslandState for the
    // listener-side state machine.
    var capsuleAutoExpand by mutableStateOf(
        sp.getBoolean("capsuleAutoExpand", false)); private set
    fun updateCapsuleAutoExpand(v: Boolean) {
        capsuleAutoExpand = v
        IslandState.autoExpand.value = v
        sp.edit().putBoolean("capsuleAutoExpand", v).apply() }
    init { IslandState.autoExpand.value = capsuleAutoExpand }
    var showLabels by mutableStateOf(sp.getBoolean("showLabels", true)); private set
    // v3: Discover is a real left-hand page (embedded feed). New key so it is ON
    // by default even if the old v2 hand-off toggle was left off.
    var discoverLeftPage by mutableStateOf(sp.getBoolean("discoverPageV3", true)); private set
    fun setBook(v: Boolean) { bookMode = v; sp.edit().putBoolean("bookMode", v).apply() }
    // v12 book centre divider: optional, styled.
    // v23 (Barney): OFF by default. One-time migration turns it off
    // for existing installs too (it defaulted on before, with no
    // record of an explicit choice); toggling it afterwards sticks.
    var bookDivider by mutableStateOf(
        if (sp.getBoolean("bookDividerV23", false))
            sp.getBoolean("bookDivider", false) else false); private set
    fun updateBookDivider(v: Boolean) { bookDivider = v
        sp.edit().putBoolean("bookDivider", v)
            .putBoolean("bookDividerV23", true).apply() }
    var bookDividerStyle by mutableStateOf(sp.getString("bookDividerStyle", "spine") ?: "spine"); private set
    fun updateBookDividerStyle(v: String) { bookDividerStyle = v; sp.edit().putString("bookDividerStyle", v).apply() }
    fun setDockRight(v: Boolean) = updateDockPosition(if (v) "right" else "left")
    fun updateDockPosition(v: String) {
        dockPosition = v; dockOnRight = v != "left"
        sp.edit().putString("dockPosition", v).putBoolean("dockOnRight", dockOnRight).apply()
    }
    fun updateLastLogicalPage(code: Int) {
        if (lastLogicalPage == code) return
        lastLogicalPage = code; sp.edit().putInt("lastLogicalPage", code).apply()
    }
    fun setIsland(v: Boolean) { islandOn = v; sp.edit().putBoolean("islandOn", v).apply() }
    fun setLabels(v: Boolean) { showLabels = v; sp.edit().putBoolean("showLabels", v).apply() }
    fun setDiscover(v: Boolean) { discoverLeftPage = v; sp.edit().putBoolean("discoverPageV3", v).apply() }
    var swipeDown by mutableStateOf(sp.getString("swipeDown", "notifications") ?: "notifications"); private set
    var swipeUp by mutableStateOf(sp.getString("swipeUp", "drawer") ?: "drawer"); private set
    fun updateSwipeDown(v: String) { swipeDown = v; sp.edit().putString("swipeDown", v).apply() }
    fun updateSwipeUp(v: String) { swipeUp = v; sp.edit().putString("swipeUp", v).apply() }
    var doubleTap by mutableStateOf(sp.getString("doubleTap", "lock") ?: "lock"); private set
    fun updateDoubleTap(v: String) { doubleTap = v; sp.edit().putString("doubleTap", v).apply() }
    // v4: google.com/discover is a 404 on the web (app-only deep link), so the
    // Discover page source is selectable. "homepage" = mobile Google homepage
    // (shows Discover cards when signed in), "news" = Google News For You,
    // "app" = hand off to the Google app.
    // v5: native RSS card feed is the default (WebView feed was sluggish on
    // device). New key so existing installs switch to it too; web sources and
    // Google app hand-off remain selectable. "feed" is Google News top
    // stories (GB) as native cards — NOT personalised Discover, labelled so.
    var discoverSource by mutableStateOf(sp.getString("discoverSourceV5", "feed") ?: "feed"); private set
    fun updateDiscoverSource(v: String) { discoverSource = v; sp.edit().putString("discoverSourceV5", v).apply() }
    // v11 left-page mode: "news" (Discover feed) / "widgets" (strictly a
    // widget page) / "off" (no left page). Migrates from the old boolean.
    // v25 modes: news / entertainment / combined / widgets / off.
    // ("social" from v23/v24 migrates to "entertainment" — Barney
    // dropped Meta/X/TikTok, so it is Reddit + YouTube only and is
    // not called social any more.)
    // v51 (Barney): default is News + Entertainment
    // ("combined") — see defaultLeftPageMode. Existing
    // stored choices are respected untouched.
    var leftPageMode by mutableStateOf(
        defaultLeftPageMode(
            sp.getString("leftPageModeV11", null),
            if (sp.contains("discoverPageV3"))
                sp.getBoolean("discoverPageV3", true) else null)
            .also {
                if (sp.getString("leftPageModeV11", null) == "social")
                    sp.edit().putString("leftPageModeV11", it).apply()
            }); private set
    fun updateLeftPageMode(v: String) {
        leftPageMode = v; discoverLeftPage = v != "off"
        sp.edit().putString("leftPageModeV11", v)
            .putBoolean("discoverPageV3", v != "off").apply()
    }
    // v25 Entertainment: Reddit + YouTube public feeds only, matched
    // to the same interests as the news feed so it is never blank,
    // plus any subreddits/channels the user adds. No account login
    // is collected. Storage keys keep their v23 names so existing
    // entries survive the rename.
    var entertainmentRedditOn by mutableStateOf(
        sp.getBoolean("entertainmentRedditOn", true)); private set
    fun updateEntertainmentRedditOn(v: Boolean) {
        entertainmentRedditOn = v
        sp.edit().putBoolean("entertainmentRedditOn", v).apply() }
    var entertainmentYoutubeOn by mutableStateOf(
        sp.getBoolean("entertainmentYoutubeOn", true)); private set
    fun updateEntertainmentYoutubeOn(v: Boolean) {
        entertainmentYoutubeOn = v
        sp.edit().putBoolean("entertainmentYoutubeOn", v).apply() }
    var entertainmentRedditSubs by mutableStateOf(
        sp.getString("socialRedditSubs", "") ?: ""); private set
    fun updateEntertainmentRedditSubs(v: String) {
        entertainmentRedditSubs = v
        sp.edit().putString("socialRedditSubs", v).apply() }
    var entertainmentYoutubeChannels by mutableStateOf(
        sp.getString("socialYoutubeChannels", "") ?: ""); private set
    fun updateEntertainmentYoutubeChannels(v: String) {
        entertainmentYoutubeChannels = v
        sp.edit().putString("socialYoutubeChannels", v).apply() }
    // v25 Combined mix habits: opens (+ dwell) per card type. The
    // mix starts news-heavy (prior 13 news : 7 entertainment, so
    // ~35% entertainment, randomised, news first) and shifts towards
    // whichever type Barney actually opens and spends time on.
    var mixNewsScore by mutableStateOf(sp.getFloat("mixNewsScore", 0f))
        private set
    var mixEntertainmentScore by mutableStateOf(
        sp.getFloat("mixEntertainmentScore", 0f)); private set
    fun entertainmentShare(): Float =
        ((7f + mixEntertainmentScore) /
            (20f + mixNewsScore + mixEntertainmentScore))
            .coerceIn(0.15f, 0.75f)
    fun resetMix() {
        mixNewsScore = 0f; mixEntertainmentScore = 0f
        sp.edit().putFloat("mixNewsScore", 0f)
            .putFloat("mixEntertainmentScore", 0f).apply()
    }
    private fun noteMix(kind: String, weight: Float) {
        if (kind == "entertainment")
            mixEntertainmentScore =
                (mixEntertainmentScore + weight).coerceAtMost(200f)
        else mixNewsScore = (mixNewsScore + weight).coerceAtMost(200f)
        sp.edit().putFloat("mixNewsScore", mixNewsScore)
            .putFloat("mixEntertainmentScore", mixEntertainmentScore)
            .apply()
    }
    // v11 Discover: multi-select sources + ON-DEVICE personalisation.
    // Affinity/interests/hidden live only in these SharedPreferences —
    // no account, no upload. Reset in settings -> Discover interests.
    private fun decodeIntMap(raw: String?): Map<String, Int> =
        raw?.split(";")?.mapNotNull { part ->
            val i = part.lastIndexOf('=')
            if (i <= 0) null else part.substring(0, i) to
                (part.substring(i + 1).toIntOrNull() ?: 0)
        }?.toMap() ?: emptyMap()
    private fun encodeIntMap(m: Map<String, Int>): String =
        m.entries.joinToString(";") { "${it.key}=${it.value}" }
    var selectedNewsSources by mutableStateOf(
        sp.getStringSet("newsSourcesV11", null)?.toSet()
            ?: setOf(sp.getString("newsSourceV11", null) ?: "google", "bbc", "guardian-uk", "sky")
                .filter { id -> newsSources.any { it.id == id } }.toSet()
                .ifEmpty { setOf("google", "bbc", "sky") }); private set
    /** Discover countries: default = device locale country (or
     *  International if unsupported); user can add more. */
    var selectedCountries by mutableStateOf(
        sp.getStringSet("newsCountriesV11", null)?.toSet()
            ?: setOf(java.util.Locale.getDefault().country.uppercase()
                .takeIf { c -> newsCountries.any { it.first == c } } ?: "INT")); private set
    fun toggleCountry(code: String) {
        val adding = code !in selectedCountries
        val next = if (adding) selectedCountries + code else selectedCountries - code
        if (next.isEmpty()) return
        selectedCountries = next
        sp.edit().putStringSet("newsCountriesV11", next).apply()
        if (adding) {
            // Auto-select that country's Google News edition so the feed
            // has stories straight away.
            val googleId = when (code) {
                "GB" -> "google"; "INT" -> "google-int"
                else -> "google-" + code.lowercase()
            }
            if (newsSources.any { it.id == googleId } && googleId !in selectedNewsSources) {
                selectedNewsSources = selectedNewsSources + googleId
                sp.edit().putStringSet("newsSourcesV11", selectedNewsSources).apply()
            }
        }
    }
    /** v58 custom RSS feeds (on-device only). */
    var customFeeds by mutableStateOf(
        decodeCustomFeeds(sp.getString("customFeedsV58", null)))
        private set
    private fun saveCustomFeeds() {
        sp.edit().putString("customFeedsV58",
            encodeCustomFeeds(customFeeds)).apply()
    }
    fun addCustomFeed(name: String, url: String, kind: String) {
        val id = "custom-" + System.currentTimeMillis()
        customFeeds = customFeeds + CustomFeed(id,
            name.ifBlank { "Custom feed" }, url, kind)
        saveCustomFeeds()
    }
    fun removeCustomFeed(id: String) {
        customFeeds = customFeeds.filter { it.id != id }
        saveCustomFeeds()
    }
    fun updateCustomFeed(feed: CustomFeed) {
        customFeeds = customFeeds.map {
            if (it.id == feed.id) feed else it }
        saveCustomFeeds()
    }
    fun moveCustomFeed(id: String, dir: Int) {
        val idx = customFeeds.indexOfFirst { it.id == id }
        val target = idx + dir
        if (idx < 0 || target !in customFeeds.indices) return
        val next = customFeeds.toMutableList()
        val item = next.removeAt(idx); next.add(target, item)
        customFeeds = next; saveCustomFeeds()
    }
    /** v58 language: "system" (default, existing users
     *  unchanged) or a language tag from I18n.kt. */
    var languageChoice by mutableStateOf(
        sp.getString("languageChoiceV58", "system") ?: "system")
        private set
    fun updateLanguageChoice(tag: String) {
        languageChoice = tag
        sp.edit().putString("languageChoiceV58", tag).apply()
        I18nState.applyChoice(tag)
    }
    fun toggleNewsSource(id: String) {
        val next = if (id in selectedNewsSources) selectedNewsSources - id
            else selectedNewsSources + id
        if (next.isEmpty()) return // keep at least one source
        selectedNewsSources = next
        sp.edit().putStringSet("newsSourcesV11", next).apply()
    }
    var sourceAffinity by mutableStateOf(decodeIntMap(sp.getString("srcAffinity", null))); private set
    var topicAffinity by mutableStateOf(decodeIntMap(sp.getString("topicAffinity", null))); private set
    /** Explicit interests: weight 1 = added, 2 = boosted, 3 = pinned,
     *  -1 = blocked/removed. Custom free-text interests included. */
    var explicitInterests by mutableStateOf(decodeIntMap(sp.getString("explicitInterests", null))); private set
    var hiddenNewsSources by mutableStateOf(
        sp.getStringSet("hiddenNewsSources", emptySet())?.toSet() ?: emptySet()); private set
    private var pendingOpenAt = 0L
    private var pendingOpenItem: NewsItem? = null
    private fun saveAffinity() {
        sp.edit().putString("srcAffinity", encodeIntMap(sourceAffinity))
            .putString("topicAffinity", encodeIntMap(topicAffinity))
            .putString("explicitInterests", encodeIntMap(explicitInterests))
            .putStringSet("hiddenNewsSources", hiddenNewsSources).apply()
    }
    fun noteArticleOpen(item: NewsItem) {
        pendingOpenAt = System.currentTimeMillis(); pendingOpenItem = item
        noteMix(item.kind, 1f)
        sourceAffinity = sourceAffinity + (item.sourceId to
            ((sourceAffinity[item.sourceId] ?: 0) + 1).coerceAtMost(20))
        var topics = topicAffinity
        for (t in item.topics) topics = topics + (t to ((topics[t] ?: 0) + 1).coerceAtMost(20))
        topicAffinity = topics
        saveAffinity()
    }
    /** Dwell: returning to the launcher 10s–10min after opening an article
     *  counts as reading it — a small extra affinity nudge. */
    fun noteArticleReturn() {
        val item = pendingOpenItem ?: return
        val dwell = System.currentTimeMillis() - pendingOpenAt
        pendingOpenItem = null
        if (dwell in 10_000..600_000) {
            // Time actually spent counts double in the Combined mix.
            noteMix(item.kind, 1f)
            var topics = topicAffinity
            for (t in item.topics) topics = topics + (t to ((topics[t] ?: 0) + 1).coerceAtMost(20))
            topicAffinity = topics
            saveAffinity()
        }
    }
    fun setExplicitInterest(topic: String, weight: Int) {
        val clean = topic.trim().replace(";", "").replace("=", "")
        if (clean.isBlank()) return
        explicitInterests = if (weight == 0) explicitInterests - clean
            else explicitInterests + (clean to weight)
        saveAffinity()
    }
    fun removeLearnedInterest(topic: String) {
        // Removing an auto-detected interest clears its learned affinity
        // and blocks it so it stops coming back (unblock in interests).
        topicAffinity = topicAffinity - topic
        explicitInterests = explicitInterests + (topic to -1)
        saveAffinity()
    }
    // v14 outside-launcher interest learning. PRIVACY-FIRST, opt-in,
    // both OFF by default. Android's sandbox means Boo(k) cannot read
    // searches or content inside other apps (no browser history, no
    // screen reading — and it never will use accessibility for this).
    // What it CAN legitimately use, only with these toggles on:
    //  1) usage-stats app affinity (which apps you use a lot),
    //  2) notification TITLES + app name from the island listener
    //     (never message bodies; messaging/mail/social excluded),
    //  3) things you deliberately share to Boo(k).
    // Each learned interest records its source and is removable below.
    var learnFromUsage by mutableStateOf(sp.getBoolean("learnFromUsage", true)); private set
    var learnFromNotifications by mutableStateOf(
        sp.getBoolean("learnFromNotifications", true)); private set
    fun updateLearnFromUsage(v: Boolean) {
        learnFromUsage = v; sp.edit().putBoolean("learnFromUsage", v).apply() }
    fun updateLearnFromNotifications(v: Boolean) {
        learnFromNotifications = v
        sp.edit().putBoolean("learnFromNotifications", v).apply() }
    // v29 maximise on-device learning (Barney), every source
    // privacy-labelled, removable, on-device only. v37:
    // learning toggles default ON; the wizard (and Settings)
    // let the user turn any of them off. A stored explicit
    // choice is always respected.
    //  - searches typed INTO Boo(k) Search / Library search,
    //  - installed apps (what you chose to install),
    //  - calendar event titles (needs READ_CALENDAR),
    //  - coarse location -> local topics (needs coarse location;
    //    only the town/area name is kept, never coordinates).
    // Plus already-existing: usage, notification titles, shares,
    // reading dwell, opens/mix habits, time-of-day app habits.
    var learnFromSearch by mutableStateOf(
        sp.getBoolean("learnFromSearch", true)); private set
    fun updateLearnFromSearch(v: Boolean) {
        learnFromSearch = v
        sp.edit().putBoolean("learnFromSearch", v).apply() }
    var learnFromInstalled by mutableStateOf(
        sp.getBoolean("learnFromInstalled", true)); private set
    fun updateLearnFromInstalled(v: Boolean) {
        learnFromInstalled = v
        sp.edit().putBoolean("learnFromInstalled", v).apply() }
    var learnFromCalendar by mutableStateOf(
        sp.getBoolean("learnFromCalendar", true)); private set
    fun updateLearnFromCalendar(v: Boolean) {
        learnFromCalendar = v
        sp.edit().putBoolean("learnFromCalendar", v).apply() }
    var learnFromLocation by mutableStateOf(
        sp.getBoolean("learnFromLocation", true)); private set
    fun updateLearnFromLocation(v: Boolean) {
        learnFromLocation = v
        sp.edit().putBoolean("learnFromLocation", v).apply() }
    // v132 Intent Engine controls. The learned profile
    // itself lives in IntentStore and never exports;
    // these are only the user's explicit choices.
    var intentEngineEnabled by mutableStateOf(
        sp.getBoolean(IntentStore.ENABLED_KEY, true)); private set
    fun updateIntentEngineEnabled(v: Boolean) {
        intentEngineEnabled = v
        sp.edit().putBoolean(IntentStore.ENABLED_KEY, v).apply()
        SuggestionRefresh.tick++ }
    var intentPausedUntil by mutableStateOf(
        sp.getLong(IntentStore.PAUSED_UNTIL_KEY, 0L)); private set
    fun updateIntentPausedUntil(v: Long) {
        intentPausedUntil = v
        sp.edit().putLong(IntentStore.PAUSED_UNTIL_KEY, v).apply()
        SuggestionRefresh.tick++ }
    var intentShowReasons by mutableStateOf(
        sp.getBoolean(IntentStore.SHOW_REASONS_KEY, true)); private set
    fun updateIntentShowReasons(v: Boolean) {
        intentShowReasons = v
        sp.edit().putBoolean(IntentStore.SHOW_REASONS_KEY, v).apply() }
    var intentSensitivity by mutableStateOf(
        sp.getString(IntentStore.SENSITIVITY_KEY, "balanced")
            ?: "balanced"); private set
    fun updateIntentSensitivity(v: String) {
        intentSensitivity = v
        sp.edit().putString(IntentStore.SENSITIVITY_KEY, v).apply()
        SuggestionRefresh.tick++ }
    // v145: smart card in the expanded capsule.
    var intentCapsuleEnabled by mutableStateOf(
        sp.getBoolean(IntentStore.CAPSULE_KEY, true)); private set
    fun updateIntentCapsuleEnabled(v: Boolean) {
        intentCapsuleEnabled = v
        sp.edit().putBoolean(IntentStore.CAPSULE_KEY, v).apply()
        SuggestionRefresh.tick++ }
    /** topic -> human source label ("BBC Sport app usage",
     *  "Notifications · Sky News", "Shared to Boo(k)"). */
    var outsideInterests by mutableStateOf<Map<String, String>>(
        (sp.getStringSet("outsideInterests", emptySet()) ?: emptySet())
            .mapNotNull { e ->
                val i = e.indexOf('|')
                if (i <= 0) null else e.substring(0, i) to e.substring(i + 1)
            }.toMap()); private set
    private fun saveOutsideInterests() {
        sp.edit().putStringSet("outsideInterests",
            outsideInterests.entries.map { "${it.key}|${it.value}" }.toSet()).apply()
    }
    fun addOutsideInterest(topic: String, source: String) {
        val clean = topic.trim().replace("|", "").replace(";", "").take(48)
        if (clean.isBlank()) return
        // Explicit choices always win: never re-add added/blocked topics.
        if ((explicitInterests[clean] ?: 0) != 0) return
        if (clean in outsideInterests) return
        if (outsideInterests.size >= 24) return
        outsideInterests = outsideInterests + (clean to source)
        saveOutsideInterests()
    }
    fun removeOutsideInterest(topic: String) {
        outsideInterests = outsideInterests - topic; saveOutsideInterests()
    }
    /** Notification listener / share intent drop learned interests in an
     *  inbox set (they run outside the activity); consumed on resume. */
    fun consumeOutsideInbox() {
        val pending = sp.getStringSet("outsideInterestInbox", emptySet())
            ?.toSet() ?: emptySet()
        if (pending.isEmpty()) return
        sp.edit().remove("outsideInterestInbox").apply()
        for (e in pending) {
            val i = e.indexOf('|')
            if (i > 0) addOutsideInterest(e.substring(0, i), e.substring(i + 1))
        }
    }
    fun hideNewsSource(id: String) { hiddenNewsSources = hiddenNewsSources + id; saveAffinity() }
    fun unhideNewsSource(id: String) { hiddenNewsSources = hiddenNewsSources - id; saveAffinity() }
    fun resetPersonalisation() {
        sourceAffinity = emptyMap(); topicAffinity = emptyMap()
        explicitInterests = emptyMap(); hiddenNewsSources = emptySet()
        outsideInterests = emptyMap(); saveOutsideInterests()
        resetMix()
        pendingOpenItem = null
        saveAffinity()
    }
    // v11 AI assistant choice for the swipe-up gesture.
    var aiAssistant by mutableStateOf(sp.getString("aiAssistant", "system") ?: "system"); private set
    fun updateAiAssistant(v: String) { aiAssistant = v; sp.edit().putString("aiAssistant", v).apply() }
    // v7: system wallpaper background (he asked to use his Android wallpaper).
    var useWallpaper by mutableStateOf(sp.getBoolean("useWallpaperV7", true)); private set
    fun updateUseWallpaper(v: Boolean) { useWallpaper = v; sp.edit().putBoolean("useWallpaperV7", v).apply() }
    // v11 clock extras + edit gesture + wallpaper target.
    // v14 home clock on/off (default ON). Weather/at-a-glance are
    // sub-toggles under it — nothing is forced, Pixel-style.
    var showClock by mutableStateOf(sp.getBoolean("showClock", true)); private set
    fun updateShowClock(v: Boolean) {
        showClock = v; sp.edit().putBoolean("showClock", v).apply() }
    // v23 clock styles: classic / bold / rounded / mono / analogue / minimal
    var clockStyle by mutableStateOf(sp.getString("clockStyle", "classic") ?: "classic")
        private set
    fun updateClockStyle(v: String) {
        clockStyle = v; sp.edit().putString("clockStyle", v).apply() }
    var showWeather by mutableStateOf(sp.getBoolean("showWeather", false)); private set
    fun updateShowWeather(v: Boolean) { showWeather = v; sp.edit().putBoolean("showWeather", v).apply() }
    var showGlance by mutableStateOf(sp.getBoolean("showGlance", false)); private set
    fun updateShowGlance(v: Boolean) { showGlance = v; sp.edit().putBoolean("showGlance", v).apply() }
    /** v24: clock footprint in grid rows on page 1. It takes space
     *  FROM the icon grid (icons/widgets cannot sit under it and
     *  page edit draws the footprint) instead of pushing the grid
     *  down, so home and added pages share bottom padding. */
    // v54 (Barney): the clock is a movable widget-like block
    // (full grid width x 2 rows) — drag it in page edit like
    // any widget. Default page 1 top rows, exactly as before;
    // existing users see no change until they move it.
    var clockPage by mutableStateOf(
        sp.getInt("clockPageV54", 0).coerceIn(0, 7)); private set
    var clockRow by mutableStateOf(
        sp.getInt("clockRowV54", 0).coerceIn(0, 7)); private set
    fun updateClockPlacement(page: Int, row: Int) {
        clockPage = page.coerceIn(0, (userPageCount - 1).coerceAtLeast(0))
        clockRow = row.coerceIn(0, 7)
        sp.edit().putInt("clockPageV54", clockPage)
            .putInt("clockRowV54", clockRow).apply() }
    /** Cells the clock occupies on [page] in a columns x rows grid. */
    fun clockCells(page: Int, columns: Int, rows: Int): Set<Pair<Int, Int>> {
        if (!showClock || page != clockPage || columns < 1 || rows < 2)
            return emptySet()
        val r0 = clockRow.coerceIn(0, rows - 2)
        val out = mutableSetOf<Pair<Int, Int>>()
        for (c in 0 until columns) for (r in r0 until r0 + 2) out += c to r
        return out
    }
    /** v103: clock as a pseudo-widget for the unified
     *  push planner (full width x 2, CLOCK_ID), so a
     *  widget/icon drop can push the clock to another
     *  row pair and the clock can push others. Null
     *  when the clock is not on [page]. */
    fun clockPseudoWidget(page: Int, columns: Int,
                          rows: Int): PlacedWidget? =
        if (!showClock || page != clockPage ||
            columns < 1 || rows < 2) null
        else PlacedWidget(page, WidgetDragState.CLOCK_ID,
            cols = columns, rows = 2, col = 0,
            row = clockRow.coerceIn(0, rows - 2))
    /** v103: widgets on [page] plus the clock pseudo-
     *  widget — the planner's widget list. */
    fun pushWidgets(page: Int, columns: Int,
                    rows: Int): List<PlacedWidget> =
        placedWidgets + listOfNotNull(
            clockPseudoWidget(page, columns, rows))
    /** v103: apply a push plan (preview = drop, same
     *  plan object). Clock move rides widgetMoves. */
    fun applyPushPlan(plan: PushPlan, page: Int) {
        if (plan.iconMoves.isNotEmpty()) {
            pinnedApps = pinnedApps.map { pin ->
                plan.iconMoves[pin.key]?.let { cell ->
                    pin.copy(page = page, col = cell.first,
                        row = cell.second) } ?: pin }
            savePinned()
        }
        val clockMove = plan.widgetMoves[
            WidgetDragState.CLOCK_ID]
        if (clockMove != null)
            updateClockPlacement(page, clockMove.second)
        val realMoves = plan.widgetMoves -
            WidgetDragState.CLOCK_ID
        if (realMoves.isNotEmpty()) {
            placedWidgets = placedWidgets.map { w ->
                realMoves[w.widgetId]?.let { cell ->
                    w.copy(page = page, col = cell.first,
                        row = cell.second) } ?: w }
            saveWidgets()
        }
    }
    fun clockReservedRows(page: Int): Int = when {
        page != clockPage || !showClock -> 0
        // v47: always two rows. v45 always shows the
        // closest alarm when one is set, so clock + date +
        // alarm could spill past a one-row footprint into
        // the first icon/widget row (Pixel videos: widget
        // sitting over the clock). Two rows is the honest
        // footprint whenever the clock is shown.
        else -> 2
    }
    /** Page-edit gesture: "longpress" / "pinch" / "both" / "off" (v135). */
    var editGesture by mutableStateOf(sp.getString("editGesture", "both") ?: "both"); private set
    fun updateEditGesture(v: String) { editGesture = v; sp.edit().putString("editGesture", v).apply() }
    /** Wallpaper apply target: "home" or "home_lock". */
    var wallpaperTarget by mutableStateOf(sp.getString("wallpaperTarget", "home") ?: "home"); private set
    fun updateWallpaperTarget(v: String) { wallpaperTarget = v; sp.edit().putString("wallpaperTarget", v).apply() }
    // v7: pending widget pick persisted — Samsung's picker/bind activities can
    // recreate the launcher (fold posture / config change), which wiped the
    // in-memory pending id in v6 and silently dropped the widget.
    var pendingWidgetId by mutableStateOf(sp.getInt("pendingWidgetId", -1)); private set
    var pendingWidgetPage by mutableStateOf(sp.getInt("pendingWidgetPage", 0)); private set
    fun setPendingWidget(id: Int, page: Int) {
        pendingWidgetId = id; pendingWidgetPage = page
        sp.edit().putInt("pendingWidgetId", id).putInt("pendingWidgetPage", page).apply()
    }
    fun clearPendingWidget() {
        pendingWidgetId = -1
        sp.edit().putInt("pendingWidgetId", -1).remove("pendingWidgetProvider").apply()
    }
    // v8: pending provider persisted too, so the bind-permission step can be
    // completed even if Samsung recreates us during picker/bind/configure.
    var pendingWidgetProvider: String?
        get() = sp.getString("pendingWidgetProvider", null)
        set(v) { sp.edit().putString("pendingWidgetProvider", v).apply() }
    // v9: home-page app grid size, "auto" or "CxR" (e.g. "5x6").
    var gridSize by mutableStateOf(sp.getString("gridSizeV9", "auto") ?: "auto"); private set
    fun updateGridSize(v: String) { gridSize = v; sp.edit().putString("gridSizeV9", v).apply() }
    // v46 (Barney): grid size is flexible sliders, not presets,
    // and each independent layout system keeps its own size
    // (defaults are the old fixed grids). Page edit adjusts
    // whichever system is on screen; Settings adjusts canonical.
    var bottomDockGridSize by mutableStateOf(
        sp.getString("bottomDockGridSizeV46", "5x5") ?: "5x5"); private set
    var fullLandscapeGridSize by mutableStateOf(
        sp.getString("fullLandscapeGridSizeV46", "8x6") ?: "8x6"); private set
    var fullPortraitGridSize by mutableStateOf(
        sp.getString("fullPortraitGridSizeV46", "6x8") ?: "6x8"); private set
    fun gridSizeFor(system: HomeLayoutSystem): String = when (system) {
        HomeLayoutSystem.Canonical -> gridSize
        HomeLayoutSystem.BottomDock -> bottomDockGridSize
        HomeLayoutSystem.FullLandscape -> fullLandscapeGridSize
        HomeLayoutSystem.FullPortrait -> fullPortraitGridSize }
    fun updateGridSizeFor(system: HomeLayoutSystem, v: String) {
        // v103 (Dávid slab): grid density change must
        // preserve PHYSICAL widget size — spans and
        // positions rescale proportionally (nearest
        // span, nearest-free/new page via
        // inheritLayout), never shrink a widget below
        // its physical/provider minimum into a broken
        // narrow tile. Icons rescale with it.
        try {
            val (oc, orr) = canonicalGrid(
                gridSizeFor(system))
            val (nc, nr) = canonicalGrid(v)
            if ((oc != nc || orr != nr) &&
                (pinnedOf(system).isNotEmpty() ||
                    widgetsOf(system).isNotEmpty())) {
                // v137: snapshot before a grid rescale
                // moves apps/widgets (bounded stack
                // dedupes by cap; slider steps share
                // the newest entries).
                if (nc < oc || nr < orr)
                    snapshotBefore(appContext,
                        "Before grid change",
                        setOf(ResetUnit.HOME_LAYOUT),
                        includeWidgets = true)
                val rescaled = inheritLayout(
                    pinnedOf(system), widgetsOf(system),
                    oc, orr, nc, nr,
                    clockPage = if (showClock) clockPage
                        else -1,
                    clockRow = clockRow)
                setPinnedOf(system, rescaled.pinned)
                setWidgetsOf(system, rescaled.widgets)
                if (rescaled.pagesNeeded > userPageCount) {
                    userPageCount = rescaled.pagesNeeded
                        .coerceIn(1, 8)
                    sp.edit().putInt("userPageCount",
                        userPageCount).apply() }
            }
        } catch (e: Throwable) { }
        when (system) {
            HomeLayoutSystem.Canonical -> updateGridSize(v)
            HomeLayoutSystem.BottomDock -> { bottomDockGridSize = v
                sp.edit().putString("bottomDockGridSizeV46", v).apply() }
            HomeLayoutSystem.FullLandscape -> { fullLandscapeGridSize = v
                sp.edit().putString("fullLandscapeGridSizeV46", v).apply() }
            HomeLayoutSystem.FullPortrait -> { fullPortraitGridSize = v
                sp.edit().putString("fullPortraitGridSizeV46", v).apply() } } }
    // v10: colour scheme. "duo" is the current style and stays the default.
    var colourScheme by mutableStateOf(sp.getString("colourSchemeV10", "duo") ?: "duo"); private set
    fun updateColourScheme(v: String) { colourScheme = v
        sp.edit().putString("colourSchemeV10", v)
            .putBoolean("appearanceExplicitV16", true).apply() }
    // v54 (Barney): icon options — original / Material You themed
    // icons / third-party icon pack — plus the Material You colour
    // scheme menu (palette + light/dark/system). All opt-in; the
    // defaults keep the exact v53 look.
    var iconStyle by mutableStateOf(
        sp.getString("iconStyleV54", "original") ?: "original"); private set
    fun updateIconStyle(v: String) {
        iconStyle = v
        sp.edit().putString("iconStyleV54", v).apply()
        // Opting into Material You icons makes the notification
        // dots match (Barney); the dot style stays changeable.
        if (v == "materialyou") updateNotificationDotStyle("materialyou")
        AppCache.invalidate() }
    var iconPackPackage by mutableStateOf(
        sp.getString("iconPackPackageV54", "") ?: ""); private set
    fun updateIconPackPackage(v: String) {
        iconPackPackage = v
        sp.edit().putString("iconPackPackageV54", v).apply()
        AppCache.invalidate() }
    var materialYouPalette by mutableStateOf(
        sp.getString("materialYouPaletteV54", "system") ?: "system")
        private set
    fun updateMaterialYouPalette(v: String) {
        materialYouPalette = v
        sp.edit().putString("materialYouPaletteV54", v).apply()
        AppCache.invalidate() }
    // v55 (Barney): icon scope — "whole" launcher (default,
    // v54 behaviour) or "home" pages/dock/folders only, with
    // the App Library and search keeping original icons.
    var iconShape by mutableStateOf(
        sp.getString("iconShapeV58", "squircle") ?: "squircle")
        private set
    fun updateIconShape(v: String) {
        iconShape = v
        sp.edit().putString("iconShapeV58", v).apply()
        AppCache.invalidate() }
    var iconScope by mutableStateOf(
        sp.getString("iconScopeV55", "whole") ?: "whole"); private set
    fun updateIconScope(v: String) {
        iconScope = v
        sp.edit().putString("iconScopeV55", v).apply()
        AppCache.invalidate() }
    var materialYouMode by mutableStateOf(
        sp.getString("materialYouModeV54", "system") ?: "system")
        private set
    fun updateMaterialYouMode(v: String) {
        materialYouMode = v
        sp.edit().putString("materialYouModeV54", v).apply()
        AppCache.invalidate() }
    // v14 hidden apps: removed from library/search/suggested/dock and
    // home pages (pins kept, so unhiding restores them), never
    // uninstalled. The hidden list itself can be locked with a PIN
    // (salted SHA-256, never stored in plain text) and/or biometrics.
    var hiddenApps by mutableStateOf(
        sp.getStringSet("hiddenApps", emptySet())?.toSet() ?: emptySet()); private set
    fun isHidden(app: AppEntry) = appKey(app) in hiddenApps
    /** v58 per-app lock (on-device list only). */
    var lockedApps by mutableStateOf(
        sp.getStringSet("lockedAppsV58", emptySet())?.toSet()
            ?: emptySet()); private set
    fun isAppLocked(app: AppEntry) = appKey(app) in lockedApps
    fun setAppLocked(app: AppEntry, locked: Boolean) {
        lockedApps = if (locked) lockedApps + appKey(app)
            else lockedApps - appKey(app)
        sp.edit().putStringSet("lockedAppsV58", lockedApps)
            .apply()
        AppLockGate.lockedVersion++
        if (!locked) AppLockGate.relockAll()
    }
    var appLockGrace by mutableStateOf(
        sp.getString("appLockGraceV58", "screenoff")
            ?: "screenoff"); private set
    fun updateAppLockGrace(v: String) {
        appLockGrace = v
        sp.edit().putString("appLockGraceV58", v).apply()
        AppLockGate.relockAll()
    }
    // v215 (Addendum S — search-provider shared
    // default, Browser v0.9.43 definition adopted
    // verbatim): with NO explicit choice, the
    // effective provider is the sibling-published
    // default (adoptedSearchProvider) when one has
    // arrived, else Google. An explicit choice
    // (searchProviderV58 present) is NEVER
    // overwritten by adoption.
    var adoptedSearchProvider by mutableStateOf(
        sp.getString("adoptedSearchProviderV215", null)); private set
    var adoptedSearchProviderFrom by mutableStateOf(
        sp.getString("adoptedSearchProviderFromV215", "")
            ?: ""); private set
    var searchProvider by mutableStateOf(
        if (sp.contains("searchProviderV58"))
            sp.getString("searchProviderV58", "google")
                ?: "google"
        else sp.getString("adoptedSearchProviderV215",
            null) ?: "google"); private set
    /** True when the user has made their own explicit
     *  provider choice (the v213/v0.9.43 rule: the
     *  presence of the key IS the explicit choice). */
    fun hasExplicitSearchProvider(): Boolean =
        sp.contains("searchProviderV58")
    fun updateSearchProvider(v: String) {
        searchProvider = v
        sp.edit().putString("searchProviderV58", v)
            .putLong("searchProviderPublishedAtV215",
                System.currentTimeMillis()).apply()
    }
    /** Adoption entry point (ProviderAdoptionCore
     *  policy already applied by the caller): store
     *  the sibling default + provenance, and refresh
     *  the effective provider when no explicit choice
     *  exists. Never touches searchProviderV58.
     *  v216: a no-op when the adoption is unchanged
     *  (same id, same provenance) — v215 rewrote the
     *  prefs and the observable state on every consume
     *  carrying a provider record. Returns true when
     *  anything actually changed. */
    fun adoptSearchProvider(id: String,
                            fromApp: String): Boolean {
        if (adoptedSearchProvider == id &&
            adoptedSearchProviderFrom == fromApp)
            return false
        adoptedSearchProvider = id
        adoptedSearchProviderFrom = fromApp
        sp.edit()
            .putString("adoptedSearchProviderV215", id)
            .putString("adoptedSearchProviderFromV215",
                fromApp).apply()
        if (!hasExplicitSearchProvider())
            searchProvider = id
        return true
    }
    // v216 (Intent Search, Option C of record): the
    // multi-engine fan-out in the Search overlay's
    // provider mode. Enabled by default — the default
    // panel is DuckDuckGo + Bing only. Opt-in engines
    // (Qwant and the pending seats) are the user's own
    // choice, stored as engine ids.
    var intentSearchEnabled by mutableStateOf(
        sp.getBoolean("intentSearchEnabledV216", true))
        ; private set
    fun updateIntentSearchEnabled(v: Boolean) {
        intentSearchEnabled = v
        sp.edit().putBoolean("intentSearchEnabledV216",
            v).apply()
    }
    var intentSearchOptIns: Set<String>
        get() = sp.getStringSet("intentSearchOptInsV216",
            emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet(
            "intentSearchOptInsV216", v).apply()
    // v215 (theme parity, merged union): the Boo(k)
    // scheme's Appearance control (System/Light/Dark),
    // mirroring the Browser. Only the book scheme
    // reads it; every other scheme is unaffected.
    var themeMode by mutableStateOf(
        sp.getString("themeModeV215", "system")
            ?: "system"); private set
    fun updateThemeMode(v: String) {
        themeMode = v
        sp.edit().putString("themeModeV215", v).apply()
    }
    // v215 (theme parity): the Browser's Accessibility
    // switches, all default OFF (= settled behaviour).
    var largeText by mutableStateOf(
        sp.getBoolean("largeTextV215", false)); private set
    fun updateLargeText(v: Boolean) {
        largeText = v
        sp.edit().putBoolean("largeTextV215", v).apply()
    }
    var reduceMotion by mutableStateOf(
        sp.getBoolean("reduceMotionV215", false)); private set
    fun updateReduceMotion(v: Boolean) {
        reduceMotion = v
        sp.edit().putBoolean("reduceMotionV215", v).apply()
        MotionPolicy.appReducedMotion = v
    }
    var reduceTransparency by mutableStateOf(
        sp.getBoolean("reduceTransparencyV215", false)); private set
    fun updateReduceTransparency(v: Boolean) {
        reduceTransparency = v
        sp.edit().putBoolean("reduceTransparencyV215", v)
            .apply()
    }
    // v215 (§8 predictive search): the per-app off
    // switch under the Intent Engine menu. Default ON
    // (the feature is inert until the profile has
    // signals — the core's cold-start contract).
    var predictiveSearchEnabled by mutableStateOf(
        sp.getBoolean("predictiveSearchV215", true)); private set
    fun updatePredictiveSearchEnabled(v: Boolean) {
        predictiveSearchEnabled = v
        sp.edit().putBoolean("predictiveSearchV215", v)
            .apply()
    }
    fun hideApp(app: AppEntry) {
        hiddenApps = hiddenApps + appKey(app)
        sp.edit().putStringSet("hiddenApps", hiddenApps).apply()
    }
    // v23: "Hidden apps" category tile at the very end of the App
    // Library (blank placeholder icons only; tap = PIN/biometric
    // vault). On by default when anything is hidden; can be turned
    // off here for the fully invisible entry (long-press title).
    var showHiddenCategory by mutableStateOf(
        sp.getBoolean("showHiddenCategory", true)); private set
    fun updateShowHiddenCategory(v: Boolean) {
        showHiddenCategory = v
        sp.edit().putBoolean("showHiddenCategory", v).apply() }
    fun unhideApp(app: AppEntry) {
        hiddenApps = hiddenApps - appKey(app)
        sp.edit().putStringSet("hiddenApps", hiddenApps).apply()
    }
    /** "unset" (ask on first open) | "pin" | "biometric" | "none". */
    var hiddenLockMode by mutableStateOf(
        sp.getString("hiddenLockMode", "unset") ?: "unset"); private set
    fun updateHiddenLockMode(v: String) {
        hiddenLockMode = v; sp.edit().putString("hiddenLockMode", v).apply() }
    var hiddenBiometric by mutableStateOf(
        sp.getBoolean("hiddenBiometric", true)); private set
    fun updateHiddenBiometric(v: Boolean) {
        hiddenBiometric = v; sp.edit().putBoolean("hiddenBiometric", v).apply() }
    var showHiddenInEdit by mutableStateOf(
        sp.getBoolean("showHiddenInEdit", false)); private set
    fun updateShowHiddenInEdit(v: Boolean) {
        showHiddenInEdit = v; sp.edit().putBoolean("showHiddenInEdit", v).apply() }
    val hasHiddenPin: Boolean get() = sp.getString("hiddenPinHash", null) != null
    // v26 App Library: category order (drag-drop reorder; Suggested
    // pinned first and Hidden pinned last, neither is in this list)
    // + sort for apps inside categories.
    var categoryOrder by mutableStateOf(
        (sp.getString("categoryOrder", "") ?: "").split(",")
            .filter { it.isNotBlank() }); private set
    fun updateCategoryOrder(v: List<String>) {
        categoryOrder = v
        sp.edit().putString("categoryOrder", v.joinToString(",")).apply() }
    /** "alpha" | "recent" | "mostUsed". */
    var categorySort by mutableStateOf(
        sp.getString("categorySort", "alpha") ?: "alpha"); private set
    fun updateCategorySort(v: String) {
        categorySort = v; sp.edit().putString("categorySort", v).apply() }
    /** v26 category-tile order: "manual" (drag order) | "alpha" |
     *  "recent" (newest app in category) | "mostUsed" (total
     *  launches in category). Suggested first / Hidden last always. */
    var categoryOrderSort by mutableStateOf(
        sp.getString("categoryOrderSort", "manual") ?: "manual"); private set
    fun updateCategoryOrderSort(v: String) {
        categoryOrderSort = v
        sp.edit().putString("categoryOrderSort", v).apply() }
    // v63 (Barney): per-app category overrides + custom
    // categories. Override wins over automatic; applied in
    // loadApps so every surface agrees. Changes invalidate
    // the app list (icons stay cached).
    var customCategories by mutableStateOf(
        decodeCustomCategories(sp.getString("customCategoriesV63", "")))
        private set
    var categoryOverrides by mutableStateOf(
        decodeCategoryOverrides(sp.getString("categoryOverridesV63", "")))
        private set
    fun allCategoryNames(): List<String> =
        Categories.all + customCategories.map { it.name }
    private fun saveCustomCategories() {
        sp.edit().putString("customCategoriesV63",
            encodeCustomCategories(customCategories)).apply() }
    private fun saveCategoryOverrides() {
        sp.edit().putString("categoryOverridesV63",
            encodeCategoryOverrides(categoryOverrides)).apply()
        AppCache.invalidateAppsOnly() }
    /** cat == null clears the override (back to Automatic). */
    fun setCategoryOverride(app: AppEntry, cat: String?) {
        categoryOverrides = if (cat == null)
            categoryOverrides - appKey(app)
        else categoryOverrides + (appKey(app) to cat)
        saveCategoryOverrides()
    }
    /** v191 (audit H7): uninstall cleanup for one
     *  package, routed through THIS shared instance.
     *  The package receiver used to rewrite the prefs
     *  key directly; the next saveCategoryOverrides()
     *  then re-encoded this instance's stale in-memory
     *  map and resurrected the removed app's override. */
    fun dropCategoryOverridesForPackage(pkg: String) {
        val kept = categoryOverrides.filterKeys {
            !it.startsWith("$pkg/") }
        if (kept.size != categoryOverrides.size) {
            categoryOverrides = kept
            saveCategoryOverrides()
        }
    }
    fun addCustomCategory(c: CustomCategory) {
        customCategories = customCategories + c
        saveCustomCategories()
    }
    fun updateCustomCategory(oldName: String, c: CustomCategory) {
        customCategories = customCategories.map {
            if (it.name == oldName) c else it }
        saveCustomCategories()
        if (c.name != oldName) {
            // Rename migrates overrides + drag order.
            categoryOverrides = categoryOverrides.mapValues {
                if (it.value == oldName) c.name else it.value }
            if (oldName in categoryOrder)
                updateCategoryOrder(categoryOrder.map {
                    if (it == oldName) c.name else it })
            saveCategoryOverrides()
        }
    }
    fun deleteCustomCategory(name: String) {
        customCategories = customCategories.filter { it.name != name }
        saveCustomCategories()
        // Its apps fall back to their automatic category.
        if (categoryOverrides.values.any { it == name }) {
            categoryOverrides = categoryOverrides.filterValues {
                it != name }
            saveCategoryOverrides()
        }
        if (name in categoryOrder)
            updateCategoryOrder(categoryOrder - name)
    }
    /** Legacy verifier (pre-v191): ONE salted SHA-256
     *  round over a 4–6-digit PIN — a ~1M space, cracked
     *  instantly from extracted prefs. Kept ONLY to
     *  verify (and then migrate) hashes stored by older
     *  builds; never written any more. */
    private fun pinHashLegacy(saltHex: String, pin: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest("$saltHex:$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
    /** v191 (audit H11): the stored verifier is now
     *  PBKDF2-HMAC-SHA256 at the sync stack's iteration
     *  count (SYNC_PBKDF2_ITERATIONS, 600k), stored as
     *  "pbkdf2$<iterations>$<hex>" so the scheme is
     *  self-describing and a legacy value is told apart
     *  by the missing prefix. */
    private fun pinHashPbkdf2(saltHex: String, pin: String): String {
        val salt = saltHex.chunked(2)
            .map { it.toInt(16).toByte() }.toByteArray()
        val dk = pbkdf2Sha256(pin, salt, SYNC_PBKDF2_ITERATIONS)
        return "pbkdf2\$" + SYNC_PBKDF2_ITERATIONS + "\$" +
            dk.joinToString("") { "%02x".format(it) }
    }
    private fun pinMatches(saltHex: String, pin: String,
                           stored: String): Boolean {
        val candidate = if (stored.startsWith("pbkdf2\$"))
            pinHashPbkdf2(saltHex, pin)
        else pinHashLegacy(saltHex, pin)
        return java.security.MessageDigest.isEqual(
            candidate.toByteArray(), stored.toByteArray())
    }
    fun setHiddenPin(pin: String) {
        val salt = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
            .joinToString("") { "%02x".format(it) }
        sp.edit().putString("hiddenPinSalt", salt)
            .putString("hiddenPinHash", pinHashPbkdf2(salt, pin))
            .remove("hiddenPinFails").remove("hiddenPinLockoutUntil").apply()
        updateHiddenLockMode("pin")
    }
    fun clearHiddenPin() {
        sp.edit().remove("hiddenPinSalt").remove("hiddenPinHash").apply()
    }
    /** Returns true on success. 5 wrong tries -> 30s lockout (persisted). */
    fun verifyHiddenPin(pin: String): Boolean {
        val lockoutUntil = sp.getLong("hiddenPinLockoutUntil", 0L)
        if (System.currentTimeMillis() < lockoutUntil) return false
        val salt = sp.getString("hiddenPinSalt", null) ?: return false
        val expected = sp.getString("hiddenPinHash", null) ?: return false
        val ok = pinMatches(salt, pin, expected)
        if (ok) {
            val edit = sp.edit().remove("hiddenPinFails")
                .remove("hiddenPinLockoutUntil")
            // v191 (audit H11): a successful verify of a
            // LEGACY (single-round SHA-256) verifier
            // migrates it to PBKDF2 in place — same salt,
            // same PIN, no user-visible step.
            if (!expected.startsWith("pbkdf2\$"))
                edit.putString("hiddenPinHash",
                    pinHashPbkdf2(salt, pin))
            edit.apply()
        } else {
            val fails = sp.getInt("hiddenPinFails", 0) + 1
            val edit = sp.edit().putInt("hiddenPinFails", fails)
            if (fails >= 5) edit.putLong("hiddenPinLockoutUntil",
                System.currentTimeMillis() + 30_000L).putInt("hiddenPinFails", 0)
            edit.apply()
        }
        return ok
    }
    fun hiddenPinLockoutSeconds(): Long {
        val until = sp.getLong("hiddenPinLockoutUntil", 0L)
        return ((until - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
    }
    // v14 element darkness slider (0 = scheme as designed, 0.6 max).
    var elementDarkness by mutableStateOf(
        sp.getFloat("elementDarkness", 0f).coerceIn(0f, 0.6f)); private set
    fun updateElementDarkness(v: Float) {
        elementDarkness = v.coerceIn(0f, 0.6f)
        sp.edit().putFloat("elementDarkness", elementDarkness)
            .putBoolean("appearanceExplicitV16", true).apply() }
    // v70 background tint slider: -1 white .. 0 clear ..
    // +1 black. Null = never moved, scheme's designed
    // scrim stands; the slider shows that scheme's
    // equivalent position until first moved.
    var backgroundTint by mutableStateOf<Float?>(
        if (sp.contains("backgroundTintV70"))
            sp.getFloat("backgroundTintV70", 0f)
                .coerceIn(-1f, 1f) else null); private set
    fun updateBackgroundTint(v: Float?) {
        backgroundTint = v?.coerceIn(-1f, 1f)
        val e = sp.edit()
            .putBoolean("appearanceExplicitV16", true)
        if (backgroundTint == null)
            e.remove("backgroundTintV70")
        else e.putFloat("backgroundTintV70", backgroundTint!!)
        e.apply() }
    var gesturePromptShown by mutableStateOf(sp.getBoolean("gesturePromptShown", false)); private set
    fun setGesturePromptShown() { gesturePromptShown = true; sp.edit().putBoolean("gesturePromptShown", true).apply() }
    /** v15.1 notification dots: "off" / "red" (plain red dot) /
     *  "number" (red pill with the count) / "colour" (dot in the app
     *  icon's dominant colour). Default red dot — Barney asked for
     *  dots; counts come from the island notification listener, so
     *  they only appear once notification access is granted. */
    var notificationDotStyle by mutableStateOf(
        sp.getString("notificationDotStyle", "red")
            ?.takeIf { it in setOf("off", "red", "number", "colour") } ?: "red"); private set
    fun updateNotificationDotStyle(v: String) {
        notificationDotStyle = v
        sp.edit().putString("notificationDotStyle", v).apply() }
    // v16 haptic feedback (see Haptics.kt): on by default, intensity
    // light/medium/strong, always respects the system haptics setting.
    var hapticFeedback by mutableStateOf(sp.getBoolean("hapticFeedback", true)); private set
    var hapticIntensity by mutableStateOf(
        sp.getString("hapticIntensity", "medium")
            ?.takeIf { it in setOf("light", "medium", "strong") } ?: "medium"); private set
    fun updateHapticFeedback(v: Boolean) {
        hapticFeedback = v; Haptics.enabled = v
        sp.edit().putBoolean("hapticFeedback", v).apply()
        if (v) Haptics.toggle() }
    fun updateHapticIntensity(v: String) {
        hapticIntensity = v; Haptics.intensity = v
        sp.edit().putString("hapticIntensity", v).apply()
        Haptics.pickup() }
    // ---- v6: user home pages, pinned apps, widgets ----
    var userPageCount by mutableStateOf(sp.getInt("userPageCount", 1).coerceIn(1, 8)); private set
    // v48 (Barney): when an icon/widget had to be added to
    // the next page, jump there. Prefs only signals; the
    // home screen decides (source page must be visible).
    var overflowJumpSource by mutableIntStateOf(-1); private set
    var overflowJumpTarget by mutableIntStateOf(-1); private set
    var overflowJumpTick by mutableIntStateOf(0); private set
    fun requestOverflowJump(sourcePage: Int, targetPage: Int) {
        if (targetPage < 0 || targetPage == sourcePage) return
        overflowJumpSource = sourcePage
        overflowJumpTarget = targetPage
        overflowJumpTick++
    }
    // v33 (Barney): two independent layout systems (see
    // HomeLayoutSystem). Canonical = outer + book + inner
    // portrait (book landscape), one shared placement set.
    // Full inner (book OFF) = independent 8x6 landscape and
    // rotated 6x8 portrait placement sets, seeded from
    // canonical / by transposing landscape on first use.
    // pinnedApps/placedWidgets always mean the ACTIVE system,
    // so every existing pin/drag/edit path edits the layout on
    // screen and never the other system.
    var activeLayout by mutableStateOf(HomeLayoutSystem.Canonical)
        private set
    private var canonicalPinned by mutableStateOf(
        parsePinned(sp.getString("pinnedApps", "")))
    private var fullLandscapePinned by mutableStateOf<List<PinnedApp>?>(
        sp.getString("pinnedAppsFullLandscape", null)?.let { parsePinned(it) })
    private var fullPortraitPinned by mutableStateOf<List<PinnedApp>?>(
        sp.getString("pinnedAppsFullPortrait", null)?.let { parsePinned(it) })
    // v37: independent bottom-dock 5x5 layout set.
    private var bottomDockPinned by mutableStateOf<List<PinnedApp>?>(
        sp.getString("pinnedAppsBottomDock", null)?.let { parsePinned(it) })
    private var canonicalWidgets by mutableStateOf(
        parseWidgets(sp.getString("placedWidgets", "")))
    private var fullLandscapeWidgets by mutableStateOf<List<PlacedWidget>?>(
        sp.getString("placedWidgetsFullLandscape", null)?.let { parseWidgets(it) })
    private var fullPortraitWidgets by mutableStateOf<List<PlacedWidget>?>(
        sp.getString("placedWidgetsFullPortrait", null)?.let { parseWidgets(it) })
    private var bottomDockWidgets by mutableStateOf<List<PlacedWidget>?>(
        sp.getString("placedWidgetsBottomDock", null)?.let { parseWidgets(it) })
    var pinnedApps: List<PinnedApp>
        get() = when (activeLayout) {
            HomeLayoutSystem.Canonical -> canonicalPinned
            HomeLayoutSystem.FullLandscape ->
                fullLandscapePinned ?: canonicalPinned
            HomeLayoutSystem.FullPortrait ->
                fullPortraitPinned ?: canonicalPinned
            HomeLayoutSystem.BottomDock ->
                bottomDockPinned ?: canonicalPinned
        }
        set(v) { when (activeLayout) {
            HomeLayoutSystem.Canonical -> canonicalPinned = v
            HomeLayoutSystem.FullLandscape -> fullLandscapePinned = v
            HomeLayoutSystem.FullPortrait -> fullPortraitPinned = v
            HomeLayoutSystem.BottomDock -> bottomDockPinned = v
        } }
    var placedWidgets: List<PlacedWidget>
        get() = when (activeLayout) {
            HomeLayoutSystem.Canonical -> canonicalWidgets
            HomeLayoutSystem.FullLandscape ->
                fullLandscapeWidgets ?: canonicalWidgets
            HomeLayoutSystem.FullPortrait ->
                fullPortraitWidgets ?: canonicalWidgets
            HomeLayoutSystem.BottomDock ->
                bottomDockWidgets ?: canonicalWidgets
        }
        set(v) { when (activeLayout) {
            HomeLayoutSystem.Canonical -> canonicalWidgets = v
            HomeLayoutSystem.FullLandscape -> fullLandscapeWidgets = v
            HomeLayoutSystem.FullPortrait -> fullPortraitWidgets = v
            HomeLayoutSystem.BottomDock -> bottomDockWidgets = v
        } }
    private fun pinnedKey(system: HomeLayoutSystem) = when (system) {
        HomeLayoutSystem.Canonical -> "pinnedApps"
        HomeLayoutSystem.FullLandscape -> "pinnedAppsFullLandscape"
        HomeLayoutSystem.FullPortrait -> "pinnedAppsFullPortrait"
        HomeLayoutSystem.BottomDock -> "pinnedAppsBottomDock" }
    private fun widgetsKey(system: HomeLayoutSystem) = when (system) {
        HomeLayoutSystem.Canonical -> "placedWidgets"
        HomeLayoutSystem.FullLandscape -> "placedWidgetsFullLandscape"
        HomeLayoutSystem.FullPortrait -> "placedWidgetsFullPortrait"
        HomeLayoutSystem.BottomDock -> "placedWidgetsBottomDock" }
    private fun savePinnedFor(system: HomeLayoutSystem,
                              list: List<PinnedApp>) {
        sp.edit().putString(pinnedKey(system), encodePinned(list)).apply() }
    private fun saveWidgetsFor(system: HomeLayoutSystem,
                               list: List<PlacedWidget>) {
        sp.edit().putString(widgetsKey(system), encodeWidgets(list)).apply() }
    private fun savePinned() = savePinnedFor(activeLayout, pinnedApps)
    private fun saveWidgets() = saveWidgetsFor(activeLayout, placedWidgets)
    private fun pinnedOf(system: HomeLayoutSystem):
            List<PinnedApp> = when (system) {
        HomeLayoutSystem.Canonical -> canonicalPinned
        HomeLayoutSystem.FullLandscape ->
            fullLandscapePinned ?: emptyList()
        HomeLayoutSystem.FullPortrait ->
            fullPortraitPinned ?: emptyList()
        HomeLayoutSystem.BottomDock ->
            bottomDockPinned ?: emptyList() }
    private fun widgetsOf(system: HomeLayoutSystem):
            List<PlacedWidget> = when (system) {
        HomeLayoutSystem.Canonical -> canonicalWidgets
        HomeLayoutSystem.FullLandscape ->
            fullLandscapeWidgets ?: emptyList()
        HomeLayoutSystem.FullPortrait ->
            fullPortraitWidgets ?: emptyList()
        HomeLayoutSystem.BottomDock ->
            bottomDockWidgets ?: emptyList() }
    private fun setPinnedOf(system: HomeLayoutSystem,
                            list: List<PinnedApp>) {
        when (system) {
            HomeLayoutSystem.Canonical ->
                canonicalPinned = list
            HomeLayoutSystem.FullLandscape ->
                fullLandscapePinned = list
            HomeLayoutSystem.FullPortrait ->
                fullPortraitPinned = list
            HomeLayoutSystem.BottomDock ->
                bottomDockPinned = list }
        savePinnedFor(system, list) }
    private fun setWidgetsOf(system: HomeLayoutSystem,
                             list: List<PlacedWidget>) {
        when (system) {
            HomeLayoutSystem.Canonical ->
                canonicalWidgets = list
            HomeLayoutSystem.FullLandscape ->
                fullLandscapeWidgets = list
            HomeLayoutSystem.FullPortrait ->
                fullPortraitWidgets = list
            HomeLayoutSystem.BottomDock ->
                bottomDockWidgets = list }
        saveWidgetsFor(system, list) }
    private fun gridOf(system: HomeLayoutSystem):
            Pair<Int, Int> =
        fullInnerGrid(system, bottomDockGridSize,
            fullLandscapeGridSize, fullPortraitGridSize)
            ?: canonicalGrid(gridSize)
    /** Switch the active layout system. v103 (Barney):
     *  inheritance BOTH ways — a layout that is not
     *  set up yet (empty icons AND widgets: side<->
     *  bottom dock, book<->fullscreen, any switch
     *  where the layout key differs) seeds from
     *  whichever other layout is populated, placed as
     *  close as possible to the original positions
     *  (inheritLayout), adding a page if items do not
     *  fit rather than dropping/overlapping. Folders
     *  ride their pins; the clock placement is global
     *  and its cells are reserved. A set-up layout is
     *  never touched. Guarded: seeding failure leaves
     *  the target empty, never a launch crash. */
    fun activateLayout(system: HomeLayoutSystem) {
        try {
            val targetEmpty = pinnedOf(system).isEmpty() &&
                widgetsOf(system).isEmpty()
            if (targetEmpty) {
                val source = HomeLayoutSystem.entries
                    .filter { it != system }
                    .maxByOrNull {
                        pinnedOf(it).size +
                            widgetsOf(it).size }
                if (source != null &&
                    pinnedOf(source).size +
                        widgetsOf(source).size > 0) {
                    val (srcCols, srcRows) = gridOf(source)
                    val (dstCols, dstRows) = gridOf(system)
                    val inherited = inheritLayout(
                        pinnedOf(source), widgetsOf(source),
                        srcCols, srcRows, dstCols, dstRows,
                        clockPage = if (showClock) clockPage
                            else -1,
                        clockRow = clockRow)
                    setPinnedOf(system, inherited.pinned)
                    setWidgetsOf(system, inherited.widgets)
                    if (inherited.pagesNeeded >
                        userPageCount) {
                        userPageCount = inherited
                            .pagesNeeded.coerceIn(1, 8)
                        sp.edit().putInt("userPageCount",
                            userPageCount).apply() }
                }
            }
        } catch (e: Throwable) { }
        activeLayout = system
    }
    /** Apply a pin change to EVERY layout system (folder
     *  dissolve/merge must not leave a dead folder pin behind
     *  in the system that is not on screen). */
    private fun mapAllPinned(
        transform: (List<PinnedApp>) -> List<PinnedApp>) {
        canonicalPinned = transform(canonicalPinned)
        savePinnedFor(HomeLayoutSystem.Canonical, canonicalPinned)
        fullLandscapePinned?.let {
            fullLandscapePinned = transform(it)
            savePinnedFor(HomeLayoutSystem.FullLandscape,
                fullLandscapePinned ?: emptyList()) }
        fullPortraitPinned?.let {
            fullPortraitPinned = transform(it)
            savePinnedFor(HomeLayoutSystem.FullPortrait,
                fullPortraitPinned ?: emptyList()) }
        bottomDockPinned?.let {
            bottomDockPinned = transform(it)
            savePinnedFor(HomeLayoutSystem.BottomDock,
                bottomDockPinned ?: emptyList()) }
    }
    private fun allPinnedStores(): List<List<PinnedApp>> = listOfNotNull(
        canonicalPinned, fullLandscapePinned, fullPortraitPinned,
        bottomDockPinned)
    private fun allWidgetStores(): List<List<PlacedWidget>> = listOfNotNull(
        canonicalWidgets, fullLandscapeWidgets, fullPortraitWidgets,
        bottomDockWidgets)
    // ---- v15 folders (see HomeData) ----
    var folders by mutableStateOf(parseFolders(sp.getString("appFoldersV15", ""))); private set
    private fun saveFolders() { sp.edit().putString("appFoldersV15", encodeFolders(folders)).apply() }
    fun folderById(id: String) = folders.firstOrNull { it.id == id }
    fun folderForKey(key: String) =
        if (isFolderKey(key)) folderById(folderIdOf(key)) else null
    /** Synthetic entry so folders flow through pins/dock/drag unchanged. */
    fun folderEntry(folder: AppFolder) = AppEntry(
        label = folder.name, packageName = "folder", className = folder.id,
        user = android.os.Process.myUserHandle(), category = "Folder", icon = null)
    fun createFolder(keys: List<String>, name: String = "Folder"): AppFolder {
        val clean = keys.distinct().filter { !isFolderKey(it) }
        val folder = AppFolder(
            id = System.currentTimeMillis().toString(36) + folders.size,
            name = name, keys = clean)
        folders = folders + folder; saveFolders(); return folder
    }
    fun renameFolder(id: String, name: String) {
        folders = folders.map { if (it.id == id)
            it.copy(name = name.trim().ifBlank { "Folder" }) else it }; saveFolders()
    }
    /** Add a key (app, or merge a whole folder) into folder [id]. */
    fun addKeysToFolder(id: String, keys: List<String>) {
        val extra = keys.flatMap { k ->
            folderForKey(k)?.keys ?: listOf(k) }.distinct()
        folders = folders.map { if (it.id == id)
            it.copy(keys = (it.keys + extra).distinct())
            else it.copy(keys = it.keys.filter { k -> k !in extra }) }
            .filter { f -> keys.none { isFolderKey(it) && folderIdOf(it) == f.id && f.id != id } }
        saveFolders()
        // Merged-away folders lose their pin/dock slots in
        // every layout system (v33).
        val merged = keys.filter { isFolderKey(it) && folderIdOf(it) != id }
        if (merged.isNotEmpty()) mapAllPinned { list ->
            list.filter { it.key !in merged } }
        merged.forEach { k ->
            dockKeys?.let { if (k in it) updateDockKeys(it - k) } }
    }
    /** Remove [key] from folder [id]. If one app remains the folder
     *  dissolves into that app (pin/dock slot keeps its place); if none,
     *  the slot goes. Returns the removed key. */
    fun removeFromFolder(id: String, key: String): String {
        val folder = folderById(id) ?: return key
        val remaining = folder.keys - key
        when {
            remaining.size >= 2 -> {
                folders = folders.map { if (it.id == id) it.copy(keys = remaining) else it }
            }
            remaining.size == 1 -> {
                folders = folders.filter { it.id != id }
                mapAllPinned { list -> list.map {
                    if (it.key == folderKey(id)) it.copy(key = remaining[0]) else it } }
                dockKeys?.let { dk -> if (folderKey(id) in dk)
                    updateDockKeys(dk.map { if (it == folderKey(id)) remaining[0] else it }) }
            }
            else -> {
                folders = folders.filter { it.id != id }
                mapAllPinned { list ->
                    list.filter { it.key != folderKey(id) } }
                dockKeys?.let { dk -> if (folderKey(id) in dk)
                    updateDockKeys(dk - folderKey(id)) }
            }
        }
        saveFolders(); return key
    }
    /** Dissolve: members become ordinary pins on [page] (first free
     *  cells via migration), folder slot removed everywhere. */
    fun dissolveFolder(id: String, page: Int) {
        val folder = folderById(id) ?: return
        folders = folders.filter { it.id != id }; saveFolders()
        dockKeys?.let { dk -> if (folderKey(id) in dk) updateDockKeys(dk - folderKey(id)) }
        val target = page.coerceIn(0, userPageCount - 1)
        // Every system that held the folder gets its members
        // back as ordinary pins on the folder's page there.
        mapAllPinned { list ->
            val slot = list.firstOrNull { it.key == folderKey(id) }
            var out = list.filter { it.key != folderKey(id) }
            if (slot != null) for (k in folder.keys)
                if (out.none { it.key == k })
                    out = out + PinnedApp(
                        slot.page.coerceIn(0, userPageCount - 1), k)
            out }
        // Active system: members land on the requested page
        // even if the folder only lived in the dock there.
        for (k in folder.keys) if (pinnedApps.none { it.key == k })
            pinnedApps = pinnedApps + PinnedApp(target, k)
        savePinned()
    }
    fun pinKey(key: String, page: Int) {
        if (pinnedApps.any { it.key == key }) return
        pinnedApps = pinnedApps + PinnedApp(
            page.coerceIn(0, userPageCount - 1), key); savePinned()
    }
    fun unpinKey(key: String) {
        pinnedApps = pinnedApps.filter { it.key != key }; savePinned()
    }
    /** Occupant key at an exact cell (folder creation target). */
    fun occupantKey(page: Int, col: Int, row: Int, columns: Int, rows: Int,
                    exceptKey: String): String? = pinnedApps.firstOrNull {
        it.page == page && it.key != exceptKey &&
            it.col.coerceIn(0, columns - 1) == col &&
            it.row.coerceIn(0, rows - 1) == row }?.key
    /** Place any key (app or folder) at a cell; see placePinnedApp. */
    fun placePinnedKey(key: String, page: Int, col: Int, row: Int,
                       columns: Int, rows: Int): Boolean {
        val target = page.coerceIn(0, userPageCount - 1)
        val existing = pinnedApps.firstOrNull { it.key == key }
        val c = col.coerceIn(0, columns - 1); val r = row.coerceIn(0, rows - 1)
        val occupant = pinnedApps.firstOrNull {
            it.page == target && it.key != key &&
                it.col.coerceIn(0, columns - 1) == c &&
                it.row.coerceIn(0, rows - 1) == r }
        val widgetCells = occupiedCells(emptyList(), placedWidgets, target, columns, rows, reservedCells = clockCells(target, columns, rows))
        var list = pinnedApps.filter { it.key != key }
        // Icon lands where dropped; blocker pushes.
        // v103: unified push — icon/folder onto a
        // widget OR the clock pushes it to the nearest
        // fitting rect (the dragged icon's vacated cell
        // is free for it). Same plan as the preview.
        val pushPlan = if (c to r in widgetCells)
            planPush(list, pushWidgets(target, columns, rows),
                target, columns, rows, c, r, 1, 1,
                exceptKey = key) else null
        if (pushPlan != null && !pushPlan.isEmpty) {
            applyPushPlan(pushPlan, target)
            if (pushPlan.iconMoves.isNotEmpty())
                list = list.map { pin ->
                    pushPlan.iconMoves[pin.key]?.let { cell ->
                        pin.copy(page = target,
                            col = cell.first,
                            row = cell.second) } ?: pin }
            list = list + PinnedApp(target, key, c, r)
        } else if (c to r in widgetCells) {
            val occ = occupiedCells(list, placedWidgets, target, columns, rows, reservedCells = clockCells(target, columns, rows))
            val free = nearestFreeCell(occ, columns, rows, c, r)
            if (free != null)
                list = list + PinnedApp(target, key, free.first, free.second)
            else {
                // v47 (Barney): not enough space on the page
                // -> automatically add a new page and land
                // there, never on top of the clock/widget.
                val np = overflowPage() ?: return false
                requestOverflowJump(target, np)
                list = list + PinnedApp(np, key, 0, 0)
            }
        } else {
            if (occupant != null) {
                list = if (existing != null && existing.col >= 0)
                    list.map { if (it.key == occupant.key)
                        it.copy(page = existing.page, col = existing.col, row = existing.row) else it }
                else {
                    val occ = occupiedCells(list.filter { it.key != occupant.key },
                        placedWidgets, target, columns, rows,
                        reservedCells = clockCells(target, columns, rows)) + (c to r)
                    val free = nearestFreeCell(occ, columns, rows, c, r)
                    if (free != null) list.map {
                        if (it.key == occupant.key) it.copy(col = free.first, row = free.second) else it }
                    else {
                        // v47: displaced occupant on a full
                        // page goes to a new page too — the
                        // old code left it stacked on the
                        // drop cell.
                        val np = overflowPage()
                        if (np != null) requestOverflowJump(target, np)
                        if (np == null) list else list.map {
                            if (it.key == occupant.key)
                                it.copy(page = np, col = 0, row = 0)
                            else it }
                    }
                }
            }
            list = list + PinnedApp(target, key, c, r)
        }
        pinnedApps = list; savePinned(); return true
    }
    /** Replace a dock slot key in place (app -> new folder), or append. */
    fun replaceDockKey(oldKey: String, newKey: String, currentKeys: List<String>) {
        val base = dockKeys ?: currentKeys
        val next = if (oldKey in base) base.map { if (it == oldKey) newKey else it }
                   else (base + newKey).take(5)
        updateDockKeys(next)
        if (dockSize < next.size) updateDockSize(next.size)
    }
    fun removeKeyFromDockShrink(key: String, currentKeys: List<String>) {
        // v23 (Barney): removing a dock icon does NOT shrink the
        // dock — smart fill tops it back up to the chosen size
        // (default 5). Reduce it manually in Settings -> Dock.
        val base = dockKeys ?: currentKeys
        if (key !in base) return
        updateDockKeys(base - key)
    }
    fun isPinned(app: AppEntry) = pinnedApps.any { it.key == appKey(app) }
    fun pinApp(app: AppEntry, page: Int) {
        if (isPinned(app)) return
        // Unplaced (-1,-1): UserPageContent migration puts it in the
        // first free cell (or placePinnedApp is used with a real cell).
        pinnedApps = pinnedApps + PinnedApp(page.coerceIn(0, userPageCount - 1), appKey(app)); savePinned()
    }
    /** v14 free placement: put [app] at an exact grid cell. If another
     *  icon sits there they SWAP (the occupant takes the dragged icon's
     *  old cell, or the nearest free cell if it came from dock/library).
     *  If a widget covers the cell, the icon lands in the nearest free
     *  cell instead. Returns false only if the page grid is full. */
    fun placePinnedApp(app: AppEntry, page: Int, col: Int, row: Int,
                       columns: Int, rows: Int): Boolean {
        val target = page.coerceIn(0, userPageCount - 1)
        val key = appKey(app)
        val existing = pinnedApps.firstOrNull { it.key == key }
        val c = col.coerceIn(0, columns - 1); val r = row.coerceIn(0, rows - 1)
        val occupant = pinnedApps.firstOrNull {
            it.page == target && it.key != key &&
                it.col.coerceIn(0, columns - 1) == c && it.row.coerceIn(0, rows - 1) == r }
        val widgetCells = occupiedCells(emptyList(), placedWidgets, target, columns, rows, reservedCells = clockCells(target, columns, rows))
        var list = pinnedApps.filter { it.key != key }
        // Icon lands where dropped; blocker pushes.
        // v103: unified push — icon/folder onto a
        // widget OR the clock pushes it to the nearest
        // fitting rect (the dragged icon's vacated cell
        // is free for it). Same plan as the preview.
        val pushPlan = if (c to r in widgetCells)
            planPush(list, pushWidgets(target, columns, rows),
                target, columns, rows, c, r, 1, 1,
                exceptKey = key) else null
        if (pushPlan != null && !pushPlan.isEmpty) {
            applyPushPlan(pushPlan, target)
            if (pushPlan.iconMoves.isNotEmpty())
                list = list.map { pin ->
                    pushPlan.iconMoves[pin.key]?.let { cell ->
                        pin.copy(page = target,
                            col = cell.first,
                            row = cell.second) } ?: pin }
            list = list + PinnedApp(target, key, c, r)
        } else if (c to r in widgetCells) {
            val occ = occupiedCells(list, placedWidgets, target, columns, rows, reservedCells = clockCells(target, columns, rows))
            val free = nearestFreeCell(occ, columns, rows, c, r)
            if (free != null)
                list = list + PinnedApp(target, key, free.first, free.second)
            else {
                // v47 (Barney): not enough space on the page
                // -> automatically add a new page and land
                // there, never on top of the clock/widget.
                val np = overflowPage() ?: return false
                requestOverflowJump(target, np)
                list = list + PinnedApp(np, key, 0, 0)
            }
        } else {
            if (occupant != null) {
                list = if (existing != null && existing.col >= 0)
                    list.map { if (it.key == occupant.key)
                        it.copy(page = existing.page, col = existing.col, row = existing.row) else it }
                else {
                    val occ = occupiedCells(list.filter { it.key != occupant.key },
                        placedWidgets, target, columns, rows,
                        reservedCells = clockCells(target, columns, rows)) + (c to r)
                    val free = nearestFreeCell(occ, columns, rows, c, r)
                    if (free != null) list.map {
                        if (it.key == occupant.key) it.copy(col = free.first, row = free.second) else it }
                    else {
                        // v47: displaced occupant on a full
                        // page goes to a new page too — the
                        // old code left it stacked on the
                        // drop cell.
                        val np = overflowPage()
                        if (np != null) requestOverflowJump(target, np)
                        if (np == null) list else list.map {
                            if (it.key == occupant.key)
                                it.copy(page = np, col = 0, row = 0)
                            else it }
                    }
                }
            }
            list = list + PinnedApp(target, key, c, r)
        }
        pinnedApps = list; savePinned(); return true
    }
    /** v14 migration + tidy: give every unplaced icon/widget on [page] a
     *  cell, in existing order, first free cells reading left-to-right,
     *  top-to-bottom (widgets first, as they used to stack above icons). */
    fun ensurePlaced(page: Int, columns: Int, rows: Int) {
        // v15: also normalise placements that no longer fit the canonical
        // grid (v14 auto grids had more columns on the inner screen, so
        // pins could sit outside 4 columns or stack on one cell after
        // clamping — the "grid overlaps" in Barney's screenshots).
        // First occupant keeps its cell; duplicates/out-of-range items
        // are re-homed to the nearest free cell in their old order.
        var widgets = placedWidgets
        var pinned = pinnedApps
        // v24: clock rows are occupied — anything sitting there
        // (from the old push-down layout) is re-homed below it.
        val widgetCells = clockCells(page, columns, rows)
            .toMutableSet()
        for (w in widgets.filter { it.page == page }) {
            if (w.col < 0) continue
            val c0 = w.col.coerceIn(0, (columns - w.cols).coerceAtLeast(0))
            val r0 = w.row.coerceIn(0, (rows - w.rows).coerceAtLeast(0))
            val cells = mutableSetOf<Pair<Int, Int>>()
            for (c in c0 until minOf(columns, c0 + w.cols))
                for (r in r0 until minOf(rows, r0 + w.rows)) cells += c to r
            if (cells.any { it in widgetCells }) {
                widgets = widgets.map { if (it.widgetId == w.widgetId)
                    it.copy(col = -1, row = -1) else it }
            } else {
                widgetCells += cells
                if (c0 != w.col || r0 != w.row) widgets = widgets.map {
                    if (it.widgetId == w.widgetId) it.copy(col = c0, row = r0) else it }
            }
        }
        val pinCells = mutableSetOf<Pair<Int, Int>>()
        for (pin in pinned.filter { it.page == page }) {
            if (pin.col < 0) continue
            val cell = pin.col to pin.row
            if (pin.col !in 0 until columns || pin.row !in 0 until rows ||
                cell in pinCells || cell in widgetCells) {
                pinned = pinned.map { if (it.key == pin.key)
                    it.copy(col = -1, row = -1) else it }
            } else pinCells += cell
        }
        // v47 (Barney): an item that does not fit on its
        // page automatically moves to the next page with
        // space, adding a new page if needed — it must
        // never render unplaced at 0,0 over the clock
        // (the Pixel widget-over-clock bug: unplaced items
        // coerced to the top-left cell when drawing).
        for (w in widgets.filter { it.page == page && it.col < 0 }) {
            var target = page
            while (true) {
                val availRows = (rows - clockReservedRows(target))
                    .coerceAtLeast(1)
                val wc = w.cols.coerceIn(1, columns)
                val wr = w.rows.coerceIn(1, availRows)
                val occ = occupiedCells(pinned, widgets, target,
                    columns, rows, exceptWidgetId = w.widgetId,
                    reservedCells = clockCells(target, columns, rows))
                val cell = nearestFreeCell(occ, columns, rows, 0, 0,
                    wc, wr)
                if (cell != null) {
                    if (target != page)
                        requestOverflowJump(page, target)
                    widgets = widgets.map {
                        if (it.widgetId == w.widgetId)
                            it.copy(page = target, cols = wc,
                                rows = wr, col = cell.first,
                                row = cell.second) else it }
                    break
                }
                // v202 Item E: pager-order advance
                // (overflowNextPage) — never -1.
                target = overflowNextPage(target,
                    userPageCount)
                    ?: overflowPage() ?: break
            }
        }
        for (pin in pinned.filter { it.page == page && it.col < 0 }) {
            var target = page
            while (true) {
                val occ = occupiedCells(pinned, widgets, target,
                    columns, rows, exceptKey = pin.key,
                    reservedCells = clockCells(target, columns, rows))
                val cell = nearestFreeCell(occ, columns, rows, 0, 0)
                if (cell != null) {
                    if (target != page)
                        requestOverflowJump(page, target)
                    pinned = pinned.map {
                        if (it.key == pin.key)
                            it.copy(page = target, col = cell.first,
                                row = cell.second) else it }
                    break
                }
                // v202 Item E: pager-order advance
                // (overflowNextPage) — never -1.
                target = overflowNextPage(target,
                    userPageCount)
                    ?: overflowPage() ?: break
            }
        }
        if (widgets != placedWidgets) { placedWidgets = widgets; saveWidgets() }
        if (pinned != pinnedApps) { pinnedApps = pinned; savePinned() }
    }
    /** v14 page-editor Auto arrange: tidy a page into reading order —
     *  widgets first (largest first, keeping their size), then icons in
     *  their current reading order — filling from the top-left with no
     *  gaps left behind. */
    fun autoArrange(page: Int, columns: Int, rows: Int) {
        val pageWidgets = placedWidgets.filter { it.page == page }
            .sortedWith(compareBy({ it.row.coerceAtLeast(0) }, { it.col.coerceAtLeast(0) }))
        val pagePinned = pinnedApps.filter { it.page == page }
            .sortedWith(compareBy({ it.row.coerceAtLeast(0) }, { it.col.coerceAtLeast(0) }))
        var widgets = placedWidgets.map {
            if (it.page == page) it.copy(col = -1, row = -1) else it }
        var pinned = pinnedApps.map {
            if (it.page == page) it.copy(col = -1, row = -1) else it }
        for (w in pageWidgets) {
            val occ = occupiedCells(pinned, widgets, page, columns, rows,
                exceptWidgetId = w.widgetId,
                reservedCells = clockCells(page, columns, rows))
            // Reading-order fill: first free slot scanning rows then cols.
            var placedAt: Pair<Int, Int>? = null
            outer@ for (r in 0..rows - w.rows.coerceAtMost(rows))
                for (c in 0..columns - w.cols.coerceAtMost(columns)) {
                    var ok = true
                    for (cc in c until c + w.cols.coerceAtMost(columns))
                        for (rr in r until r + w.rows.coerceAtMost(rows))
                            if (cc to rr in occ) { ok = false; break }
                    if (ok) { placedAt = c to r; break@outer }
                }
            // v47: never fall back to 0,0 (over the clock);
            // overflow to a new page, or stay unplaced
            // (invisible) if every page is full.
            val cell = placedAt
            widgets = widgets.map { if (it.widgetId == w.widgetId)
                if (cell != null) it.copy(col = cell.first,
                    row = cell.second)
                else overflowPage()?.let { np ->
                    requestOverflowJump(page, np)
                    it.copy(page = np, col = 0, row = 0) }
                    ?: it.copy(col = -1, row = -1)
                else it }
        }
        for (pin in pagePinned) {
            val occ = occupiedCells(pinned, widgets, page, columns, rows, exceptKey = pin.key, reservedCells = clockCells(page, columns, rows))
            var cell: Pair<Int, Int>? = null
            outer@ for (r in 0 until rows) for (c in 0 until columns)
                if (c to r !in occ) { cell = c to r; break@outer }
            pinned = pinned.map { if (it.key == pin.key)
                if (cell != null) it.copy(col = cell.first,
                    row = cell.second)
                else overflowPage()?.let { np ->
                    requestOverflowJump(page, np)
                    it.copy(page = np, col = 0, row = 0) }
                    ?: it.copy(col = -1, row = -1)
                else it }
        }
        placedWidgets = widgets; saveWidgets()
        pinnedApps = pinned; savePinned()
    }
    fun unpinApp(app: AppEntry) { pinnedApps = pinnedApps.filter { it.key != appKey(app) }; savePinned() }
    fun movePinned(app: AppEntry, toPage: Int) {
        // Menu move: land unplaced on the target page; migration gives it
        // the first free cell there (its old cell may be taken/full).
        val target = toPage.coerceIn(0, userPageCount - 1)
        pinnedApps = pinnedApps.map {
            if (it.key == appKey(app)) it.copy(page = target, col = -1, row = -1) else it }
        savePinned()
    }
    /** v47: a fresh page for overflow placement, or null
     *  at the eight-page cap. */
    fun overflowPage(): Int? =
        if (userPageCount < 8) addPage() else null
    fun addPage(): Int {
        if (userPageCount < 8) { userPageCount++; sp.edit().putInt("userPageCount", userPageCount).apply() }
        return userPageCount - 1
    }
    fun pageIsEmpty(page: Int) =
        allPinnedStores().all { list -> list.none { it.page == page } } &&
        allWidgetStores().all { list -> list.none { it.page == page } }
    /** Removes an empty page (never the last remaining page); later pages shift down. */
    fun removePage(page: Int): Boolean {
        if (userPageCount <= 1 || page !in 0 until userPageCount || !pageIsEmpty(page)) return false
        mapAllPinned { list -> list.map {
            if (it.page > page) it.copy(page = it.page - 1) else it } }
        canonicalWidgets = canonicalWidgets.map {
            if (it.page > page) it.copy(page = it.page - 1) else it }
        saveWidgetsFor(HomeLayoutSystem.Canonical, canonicalWidgets)
        fullLandscapeWidgets?.let { list ->
            fullLandscapeWidgets = list.map {
                if (it.page > page) it.copy(page = it.page - 1) else it }
            saveWidgetsFor(HomeLayoutSystem.FullLandscape,
                fullLandscapeWidgets ?: emptyList()) }
        fullPortraitWidgets?.let { list ->
            fullPortraitWidgets = list.map {
                if (it.page > page) it.copy(page = it.page - 1) else it }
            saveWidgetsFor(HomeLayoutSystem.FullPortrait,
                fullPortraitWidgets ?: emptyList()) }
        bottomDockWidgets?.let { list ->
            bottomDockWidgets = list.map {
                if (it.page > page) it.copy(page = it.page - 1) else it }
            saveWidgetsFor(HomeLayoutSystem.BottomDock,
                bottomDockWidgets ?: emptyList()) }
        // v101: the clock block shifts with its page
        // (removePage never adjusted it before).
        if (clockPage > page) updateClockPlacement(
            clockPage - 1, clockRow)
        userPageCount--
        sp.edit().putInt("userPageCount", userPageCount).apply()
        return true
    }
    /** v101 (Barney): pages left empty disappear when
     *  page edit closes. Removes every empty page
     *  (clock page counts as occupied, at least one
     *  page always remains) and returns where
     *  [currentPage] lands afterwards. */
    fun removeEmptyPages(currentPage: Int): Int {
        val occupied = mutableSetOf<Int>()
        allPinnedStores().forEach { list ->
            list.forEach { if (it.page >= 0) occupied += it.page } }
        allWidgetStores().forEach { list ->
            list.forEach { if (it.page >= 0) occupied += it.page } }
        val removed = emptyPagesToRemove(userPageCount, occupied,
            if (showClock) clockPage else null)
        if (removed.isEmpty())
            return currentPage.coerceIn(0,
                (userPageCount - 1).coerceAtLeast(0))
        val landing = remapPageAfterRemoval(currentPage,
            removed, userPageCount)
        removed.forEach { removePage(it) }
        return landing.coerceIn(0,
            (userPageCount - 1).coerceAtLeast(0))
    }
    // v11: customisable dock. null = automatic defaults; a stored list
    // (possibly empty) is Barnabas's own choice, in his order, max 5
    // favourites (the v10 cap) + 2 recents after the divider.
    var dockKeys by mutableStateOf<List<String>?>(
        sp.getString("dockAppsV11", null)?.let { raw -> raw.split(";").filter { it.isNotBlank() } }); private set
    private fun saveDock() {
        val v = dockKeys
        if (v == null) sp.edit().remove("dockAppsV11").apply()
        else sp.edit().putString("dockAppsV11", v.joinToString(";")).apply()
    }
    fun updateDockKeys(keys: List<String>) { dockKeys = keys.distinct().take(5); saveDock() }
    /** v91 (Barney): Automatic dock is a one-time
     *  reset button, not an always-on mode. Reset
     *  writes Boo(k)'s picks as the dock list once;
     *  after that it is simply your dock, customisable
     *  like any other, and never re-picks itself. */
    fun resetDock(apps: List<AppEntry>) {
        dockKeys = defaultDock(apps)
            .filter { appKey(it) !in hiddenApps }
            .map { appKey(it) }.distinct().take(5)
        saveDock() }
    // v12 smart dock fill: pinned < 5 -> fill the empty slots with the
    // most-used apps for his habits (usage stats + launches from here,
    // with a same-time-of-day boost). Toggleable; on by default.
    var dockSmartFill by mutableStateOf(sp.getBoolean("dockSmartFill", true)); private set
    fun updateDockSmartFill(v: Boolean) { dockSmartFill = v; sp.edit().putBoolean("dockSmartFill", v).apply() }
    // v71 (Barney): recent apps after the divider are
    // optional. On (default, unchanged) = up to 2 recents
    // fill slots left after pinned/smart-fill apps; off =
    // dock shows only the dock-set apps, no recents.
    // Independent of Automatic/Customise and smart fill:
    // Automatic still picks the favourites, this only
    // controls the recents section after them.
    var dockRecents by mutableStateOf(sp.getBoolean("dockRecents", true)); private set
    fun updateDockRecents(v: Boolean) { dockRecents = v; sp.edit().putBoolean("dockRecents", v).apply() }
    // v74 (Barney): optional Boo(k) Taskbar (Samsung
    // foldable taskbar mimic). Default OFF. Summon:
    // "tap" handle (default, avoids nav-bar gestures),
    // "swipe" up from handle, or "both".
    var taskbarEnabled by mutableStateOf(sp.getBoolean("taskbarEnabled", false)); private set
    fun updateTaskbarEnabled(v: Boolean) { taskbarEnabled = v; sp.edit().putBoolean("taskbarEnabled", v).apply() }
    var taskbarSummon by mutableStateOf(sp.getString("taskbarSummon", "tap") ?: "tap"); private set
    var taskbarShowcaseSeen by mutableStateOf(
        sp.getBoolean("taskbarShowcaseSeen", false)); private set
    fun markTaskbarShowcaseSeen() { taskbarShowcaseSeen = true
        sp.edit().putBoolean("taskbarShowcaseSeen", true).apply() }
    fun updateTaskbarSummon(v: String) { taskbarSummon = v; sp.edit().putString("taskbarSummon", v).apply() }
    // v81 (Barney): only the side-dock taskbar can
    // be swiped out; bottom taskbar tap-only (no
    // swipe-up summon). Default on per his request;
    // off restores swipe summon everywhere.
    var taskbarSideSwipeOnly by mutableStateOf(
        sp.getBoolean("taskbarSideSwipeOnly", true)); private set
    fun updateTaskbarSideSwipeOnly(v: Boolean) {
        taskbarSideSwipeOnly = v
        sp.edit().putBoolean("taskbarSideSwipeOnly", v).apply() }
    // v88 (Barney): taskbar on both screens / inner
    // only / outer only (foldables; slab ignores).
    var taskbarScreens by mutableStateOf(
        sp.getString("taskbarScreens", "both") ?: "both")
        private set
    fun updateTaskbarScreens(v: String) {
        if (!taskbarScreensValid(v)) return
        taskbarScreens = v
        sp.edit().putString("taskbarScreens", v).apply() }
    // v135 (Brick 1.2): Edge-panel / One Hand
    // Operation+ conflict helper. Boo(k) cannot see
    // OEM edge handles, so the user moves ours.
    // Defaults are exactly the settled handle:
    // dock edge, no offset, tap+swipe, faint 0.30,
    // standard size. The summoned taskbar still
    // opens at the dock; only the handle moves.
    var taskbarHandleEdge by mutableStateOf(
        sp.getString("taskbarHandleEdge", "dock") ?: "dock")
        private set
    fun updateTaskbarHandleEdge(v: String) {
        if (v !in listOf("dock", "left", "right", "bottom"))
            return
        taskbarHandleEdge = v
        sp.edit().putString("taskbarHandleEdge", v).apply() }
    var taskbarHandleOffsetDp by mutableStateOf(
        sp.getInt("taskbarHandleOffsetDp", 0)); private set
    fun updateTaskbarHandleOffsetDp(v: Int) {
        taskbarHandleOffsetDp = v.coerceIn(-240, 240)
        sp.edit().putInt("taskbarHandleOffsetDp",
            taskbarHandleOffsetDp).apply() }
    var taskbarHandleTapOnly by mutableStateOf(
        sp.getBoolean("taskbarHandleTapOnly", false))
        private set
    fun updateTaskbarHandleTapOnly(v: Boolean) {
        taskbarHandleTapOnly = v
        sp.edit().putBoolean("taskbarHandleTapOnly", v)
            .apply() }
    var taskbarHandleOpacity by mutableStateOf(
        sp.getFloat("taskbarHandleOpacity",
            TASKBAR_HANDLE_FILL_ALPHA)); private set
    fun updateTaskbarHandleOpacity(v: Float) {
        taskbarHandleOpacity = taskbarHandleAlpha(v)
        sp.edit().putFloat("taskbarHandleOpacity",
            taskbarHandleOpacity).apply() }
    var taskbarHandleSize by mutableStateOf(
        sp.getString("taskbarHandleSize", "standard")
            ?: "standard"); private set
    fun updateTaskbarHandleSize(v: String) {
        if (v !in listOf("small", "standard", "large"))
            return
        taskbarHandleSize = v
        sp.edit().putString("taskbarHandleSize", v).apply() }
    fun resetTaskbarHandle() {
        taskbarHandleEdge = "dock"
        taskbarHandleOffsetDp = 0
        taskbarHandleTapOnly = false
        taskbarHandleOpacity = TASKBAR_HANDLE_FILL_ALPHA
        taskbarHandleSize = "standard"
        sp.edit().putString("taskbarHandleEdge", "dock")
            .putInt("taskbarHandleOffsetDp", 0)
            .putBoolean("taskbarHandleTapOnly", false)
            .putFloat("taskbarHandleOpacity",
                TASKBAR_HANDLE_FILL_ALPHA)
            .putString("taskbarHandleSize", "standard")
            .apply() }
    // v135: pancake long-press remap. Default
    // "dismiss" preserves settled behaviour, now
    // with Undo; "minimise" keeps it minimised,
    // "none" does nothing.
    // v138 (audit must-fix 10): fold posture.
    // Default avoids hinge/Flex half in tabletop
    // and book half-open; "keep positions" opts out.
    // Flat/cover/slab never move either way.
    var foldPostureAvoid by mutableStateOf(
        sp.getBoolean("foldPostureAvoid", true))
        private set
    fun updateFoldPostureAvoid(v: Boolean) {
        foldPostureAvoid = v
        sp.edit().putBoolean("foldPostureAvoid", v)
            .apply() }
    var pancakeLongPress by mutableStateOf(
        sp.getString("pancakeLongPress", "dismiss")
            ?: "dismiss"); private set
    fun updatePancakeLongPress(v: String) {
        if (v !in listOf("dismiss", "minimise", "none"))
            return
        pancakeLongPress = v
        sp.edit().putString("pancakeLongPress", v).apply() }
    // v88: launcher's exact dock frame, recorded on
    // home so the taskbar copy lands pixel-exact.
    var dockFrameTopDp by mutableStateOf(
        sp.getFloat("dockFrameTopDp", -1f)); private set
    var dockFrameBottomDp by mutableStateOf(
        sp.getFloat("dockFrameBottomDp", -1f)); private set
    var dockFrameScreenWDp by mutableStateOf(
        sp.getInt("dockFrameScreenWDp", 0)); private set
    var dockFrameScreenHDp by mutableStateOf(
        sp.getInt("dockFrameScreenHDp", 0)); private set
    // v123: measured side-dock centre/height/bias
    // on home, so the taskbar trigger handle sits
    // exactly in the middle of the dock over other
    // apps (David: trigger overshot a moved dock).
    var dockCentreDp by mutableStateOf(
        sp.getFloat("dockCentreDp", -1f)); private set
    var dockCentreHeightDp by mutableStateOf(
        sp.getFloat("dockCentreHeightDp", 0f))
        private set
    var dockCentreBias by mutableStateOf(
        sp.getFloat("dockCentreBias", Float.NaN))
        private set
    var dockCentreScreenWDp by mutableStateOf(
        sp.getInt("dockCentreScreenWDp", 0)); private set
    var dockCentreScreenHDp by mutableStateOf(
        sp.getInt("dockCentreScreenHDp", 0)); private set
    fun recordDockCentre(centre: Float, height: Float,
                         bias: Float, w: Int, h: Int) {
        if (kotlin.math.abs(centre - dockCentreDp) < 0.5f &&
            kotlin.math.abs(height -
                dockCentreHeightDp) < 0.5f &&
            kotlin.math.abs(bias - dockCentreBias) < 0.005f &&
            w == dockCentreScreenWDp &&
            h == dockCentreScreenHDp) return
        dockCentreDp = centre
        dockCentreHeightDp = height
        dockCentreBias = bias
        dockCentreScreenWDp = w
        dockCentreScreenHDp = h
        sp.edit().putFloat("dockCentreDp", centre)
            .putFloat("dockCentreHeightDp", height)
            .putFloat("dockCentreBias", bias)
            .putInt("dockCentreScreenWDp", w)
            .putInt("dockCentreScreenHDp", h).apply() }
    fun recordDockFrame(top: Float, bottom: Float,
                        w: Int, h: Int) {
        if (kotlin.math.abs(top - dockFrameTopDp) < 0.5f &&
            kotlin.math.abs(bottom - dockFrameBottomDp) < 0.5f &&
            w == dockFrameScreenWDp &&
            h == dockFrameScreenHDp) return
        dockFrameTopDp = top; dockFrameBottomDp = bottom
        dockFrameScreenWDp = w; dockFrameScreenHDp = h
        sp.edit().putFloat("dockFrameTopDp", top)
            .putFloat("dockFrameBottomDp", bottom)
            .putInt("dockFrameScreenWDp", w)
            .putInt("dockFrameScreenHDp", h).apply() }
    // v99: launcher's exact capsule card top (dp,
    // root coords), recorded on home so the overlay
    // capsule lands on the home pixels over apps.
    var capsuleFrameTopDp by mutableStateOf(
        sp.getFloat("capsuleFrameTopDp", -1f)); private set
    var capsuleFrameScreenWDp by mutableStateOf(
        sp.getInt("capsuleFrameScreenWDp", 0)); private set
    var capsuleFrameScreenHDp by mutableStateOf(
        sp.getInt("capsuleFrameScreenHDp", 0)); private set
    // v101: per-surface recorded home tops.
    var capsuleFrames by mutableStateOf(
        sp.getString("capsuleFrames", "") ?: ""); private set
    // v103: THE capsule anchor — home card top in
    // physical px, keyed by window-metrics bounds px.
    // Shared by home (writer) and overlay (reader);
    // see capsuleAnchorTopPx. Legacy dp frames above
    // are no longer read for placement.
    var capsuleAnchorsPx by mutableStateOf(
        sp.getString("capsuleAnchorsPx", "") ?: "")
        private set
    fun recordCapsuleAnchorPx(topPx: Int, wPx: Int,
                              hPx: Int) {
        if (topPx !in 0..800 || wPx <= 0 || hPx <= 0)
            return
        if (capsuleAnchorTopPx(capsuleAnchorsPx,
                wPx, hPx) == topPx &&
            capsuleAnchorsPx.contains("${wPx}x${hPx}:"))
            return
        capsuleAnchorsPx = capsuleAnchorsWith(
            capsuleAnchorsPx, topPx, wPx, hPx)
        sp.edit().putString("capsuleAnchorsPx",
            capsuleAnchorsPx).apply() }
    fun recordCapsuleFrame(top: Float, w: Int, h: Int) {
        if (!top.isFinite() || top !in 0f..200f) return
        if (kotlin.math.abs(top - capsuleFrameTopDp) < 0.5f &&
            w == capsuleFrameScreenWDp &&
            h == capsuleFrameScreenHDp &&
            capsuleFrameTopFor(capsuleFrames, w, h) >= 0f) return
        capsuleFrameTopDp = top
        capsuleFrameScreenWDp = w
        capsuleFrameScreenHDp = h
        capsuleFrames = capsuleFramesWith(capsuleFrames, top, w, h)
        sp.edit().putString("capsuleFrames", capsuleFrames)
            .putFloat("capsuleFrameTopDp", top)
            .putInt("capsuleFrameScreenWDp", w)
            .putInt("capsuleFrameScreenHDp", h).apply() }
    // v77 (Dávid): search-button style — "separate"
    // (original pill, default), "fused" (inside the
    // dock after a separator), "hidden" (no visual
    // buttons; search via gesture).
    var searchButtonStyle by mutableStateOf(
        sp.getString("searchButtonStyle", "separate")
            ?: "separate"); private set
    fun updateSearchButtonStyle(v: String) {
        searchButtonStyle = v
        sp.edit().putString("searchButtonStyle", v).apply() }
    // v78 (Barney): frameless dock + search — no
    // background/frame at all, icons float on the
    // wallpaper. Default off; taskbar copy follows.
    var sideDockBias by mutableStateOf(
        sideDockBiasClamped(sp.getFloat(
            "sideDockBias", SIDE_DOCK_BIAS_DEFAULT)))
        private set
    fun updateSideDockBias(v: Float) {
        sideDockBias = sideDockBiasClamped(v)
        sp.edit().putFloat("sideDockBias",
            sideDockBias).apply() }
    /** v120 (Barney): menu button resetting dock
     *  position + side-dock height to defaults
     *  (right, bias -0.35) in one tap. */
    fun resetDockPositionAndHeight() {
        updateDockPosition("right")
        updateSideDockBias(SIDE_DOCK_BIAS_DEFAULT) }
    var dockFrameless by mutableStateOf(
        sp.getBoolean("dockFrameless", false)); private set
    fun updateDockFrameless(v: Boolean) {
        dockFrameless = v
        sp.edit().putBoolean("dockFrameless", v).apply() }
    /** v14 dock size: TOTAL favourite icons shown, smart fill included
     *  (1..5, default 5 — set 4 and autofill stops at 4 total, set 2
     *  for a tiny dock). Logic, kept deliberately simple:
     *   - smart fill only ever fills UP TO this size (it is the target);
     *   - dropping/pinning an app onto the dock grows the size to fit
     *     it, up to the max of 5;
     *   - dragging an app OFF the dock (to a page) or removing it from
     *     the dock menu shrinks the size by one (min 1), so the dock
     *     visibly shrinks instead of smart fill sneaking a replacement in;
     *   - unpinning in the dock picker keeps the size, so choosing
     *     fewer pinned apps there leaves room for smart fill. */
    var dockSize by mutableStateOf(sp.getInt("dockSizeV14", 5).coerceIn(1, 5)); private set
    fun updateDockSize(v: Int) {
        dockSize = v.coerceIn(1, 5); sp.edit().putInt("dockSizeV14", dockSize).apply()
    }
    /** Add [app] to the dock (drop / menu). Grows dockSize to fit, max 5.
     *  Returns false if the dock already holds 5 pinned apps. */
    fun addToDock(app: AppEntry, currentPinnedDock: List<AppEntry>): Boolean {
        val base = dockKeys ?: currentPinnedDock.map { appKey(it) }
        val key = appKey(app)
        if (key in base) return true
        if (base.size >= 5) return false
        updateDockKeys(base + key)
        if (dockSize < base.size + 1) updateDockSize(base.size + 1)
        return true
    }
    /** v19: add at a specific insertion index (live dock slot). */
    fun addToDockAt(app: AppEntry, currentPinnedDock: List<AppEntry>, index: Int): Boolean {
        val base = dockKeys ?: currentPinnedDock.map { appKey(it) }
        val key = appKey(app)
        if (key in base) return true
        if (base.size >= 5) return false
        val keys = base.toMutableList()
        keys.add(index.coerceIn(0, keys.size), key)
        updateDockKeys(keys)
        if (dockSize < base.size + 1) updateDockSize(base.size + 1)
        return true
    }
    /** Remove [app] from the dock; smart fill refills to dockSize. */
    fun removeFromDockShrink(app: AppEntry, currentPinnedDock: List<AppEntry>) {
        val base = dockKeys ?: currentPinnedDock.map { appKey(it) }
        val key = appKey(app)
        if (key !in base) return
        updateDockKeys(base - key)
    }
    fun toggleDockApp(app: AppEntry, currentDock: List<AppEntry>): Boolean {
        val base = dockKeys ?: currentDock.map { appKey(it) }
        val key = appKey(app)
        return if (key in base) { updateDockKeys(base - key); true }
        else if (base.size >= 5) false
        else { updateDockKeys(base + key)
            if (dockSize < base.size + 1) updateDockSize(base.size + 1); true }
    }
    fun moveDockApp(app: AppEntry, delta: Int, currentDock: List<AppEntry>) {
        val base = (dockKeys ?: currentDock.map { appKey(it) }).toMutableList()
        val i = base.indexOf(appKey(app)); if (i < 0) return
        val j = (i + delta).coerceIn(0, base.size - 1)
        if (i != j) { base.removeAt(i); base.add(j, appKey(app)); updateDockKeys(base) }
    }
    /** v11 drag-reorder within a page: page subset order changes, other
     *  pages' relative order untouched. */
    fun reorderPinned(page: Int, fromIndex: Int, toIndex: Int) {
        val pageItems = pinnedApps.filter { it.page == page }.toMutableList()
        if (fromIndex !in pageItems.indices || toIndex !in pageItems.indices || fromIndex == toIndex) return
        val item = pageItems.removeAt(fromIndex); pageItems.add(toIndex, item)
        var next = 0
        pinnedApps = pinnedApps.map { if (it.page == page) pageItems[next++] else it }
        savePinned()
    }
    /** v136: one-cell pinned move for TalkBack custom
     *  actions (Move left/right/up/down in page edit).
     *  Swaps with a pinned neighbour, moves into an
     *  empty cell, and refuses clock/widget cells and
     *  grid edges — the same occupancy the drag drop
     *  respects, without inventing a push. */
    fun movePinnedByCell(key: String, page: Int,
                         dCol: Int, dRow: Int,
                         columns: Int, rows: Int): Boolean {
        val pin = pinnedApps.firstOrNull {
            it.key == key && it.page == page } ?: return false
        if (pin.col < 0 || pin.row < 0) return false
        val target = pinnedCellMoveTarget(pin.col, pin.row,
            dCol, dRow, columns, rows) ?: return false
        if (target in clockCells(page, columns, rows))
            return false
        if (placedWidgets.any { w ->
                w.page == page && w.col >= 0 && w.row >= 0 &&
                    target.first in w.col until w.col + w.cols &&
                    target.second in w.row until w.row + w.rows })
            return false
        val occupant = pinnedApps.firstOrNull {
            it.page == page && it.key != key &&
                it.col == target.first &&
                it.row == target.second }
        pinnedApps = pinnedApps.map { item ->
            when (item.key) {
                key -> item.copy(col = target.first,
                    row = target.second)
                occupant?.key -> item.copy(col = pin.col,
                    row = pin.row)
                else -> item
            } }
        savePinned()
        return true
    }
    /** Dragged off the page edge: move to the end of another page. */
    fun movePinnedToPageEnd(app: AppEntry, toPage: Int) {
        val target = toPage.coerceIn(0, userPageCount - 1)
        val item = pinnedApps.firstOrNull { it.key == appKey(app) } ?: return
        pinnedApps = pinnedApps.filter { it.key != appKey(app) } +
            item.copy(page = target, col = -1, row = -1)
        savePinned()
    }
    fun addWidget(page: Int, widgetId: Int,
                  cols: Int = 4, rows: Int = 2,
                  sizeOptions: List<Pair<Int, Int>> =
                      emptyList()) {
        // page -2 = the strictly-widgets left page (v11).
        // v102 (Barney): largest offered size that fits
        // the CURRENT page's free space lands there
        // (Suggested 4x2 -> 3x2 when only 3x2 fits);
        // only when no offered size fits does it stay
        // unplaced for ensurePlaced to overflow to a
        // new page at the default size.
        val target = if (page == -2) -2 else page.coerceIn(0, userPageCount - 1)
        val dc = cols.coerceIn(1, 8); val dr = rows.coerceIn(1, 8)
        val (gridCols, gridRows) = canonicalGrid(
            gridSizeFor(activeLayout))
        val occ = occupiedCells(pinnedApps, placedWidgets,
            target, gridCols, gridRows,
            reservedCells = clockCells(target, gridCols,
                gridRows))
        val fit = largestFittingWidgetSize(sizeOptions,
            dc, dr, occ, gridCols, gridRows)
        placedWidgets = placedWidgets + if (fit != null)
            PlacedWidget(target, widgetId, fit.first.first,
                fit.first.second, fit.second.first,
                fit.second.second)
            else PlacedWidget(target, widgetId, dc, dr)
        saveWidgets()
    }
    /** v101 (Barney): built-in Suggested apps widget,
     *  placed like any widget (ensurePlaced homes it). */
    fun addSuggestedWidget(page: Int) {
        val id = nextSuggestedWidgetId(
            allWidgetStores().flatten())
        addWidget(page, id, 4, 2,
            listOf(2 to 1, 2 to 2, 3 to 2, 4 to 2))
    }
    fun removeWidget(widgetId: Int) {
        // Removal is removal in every layout system.
        canonicalWidgets = canonicalWidgets.filter { it.widgetId != widgetId }
        saveWidgetsFor(HomeLayoutSystem.Canonical, canonicalWidgets)
        fullLandscapeWidgets?.let { list ->
            fullLandscapeWidgets = list.filter { it.widgetId != widgetId }
            saveWidgetsFor(HomeLayoutSystem.FullLandscape,
                fullLandscapeWidgets ?: emptyList()) }
        fullPortraitWidgets?.let { list ->
            fullPortraitWidgets = list.filter { it.widgetId != widgetId }
            saveWidgetsFor(HomeLayoutSystem.FullPortrait,
                fullPortraitWidgets ?: emptyList()) }
        bottomDockWidgets?.let { list ->
            bottomDockWidgets = list.filter { it.widgetId != widgetId }
            saveWidgetsFor(HomeLayoutSystem.BottomDock,
                bottomDockWidgets ?: emptyList()) }
    }
    /** v47: validated resize. The new size must fit the
     *  grid without covering the clock rows or another
     *  item: keep the current cell if it fits there, else
     *  the nearest free slot on the page, else a new page.
     *  At the page cap with nowhere to fit, the old size
     *  is kept rather than overlapping anything. */
    fun resizeWidget(widgetId: Int, cols: Int, rows: Int,
                     gridCols: Int = 8, gridRows: Int = 8,
                     scalePct: Int? = null,
                     nativeCols: Int? = null,
                     nativeRows: Int? = null): Boolean {
        val w = placedWidgets.firstOrNull {
            it.widgetId == widgetId } ?: return false
        val nc = cols.coerceIn(1, gridCols.coerceAtLeast(1))
        val availRows = (gridRows - clockReservedRows(w.page))
            .coerceAtLeast(1)
        val nr = rows.coerceIn(1, availRows)
        fun fits(page: Int, col: Int, row: Int): Boolean {
            if (col < 0 || row < 0 ||
                col + nc > gridCols || row + nr > gridRows)
                return false
            val occ = occupiedCells(pinnedApps, placedWidgets,
                page, gridCols, gridRows,
                exceptWidgetId = widgetId,
                reservedCells = clockCells(page, gridCols, gridRows))
            for (c in col until col + nc)
                for (r in row until row + nr)
                    if (c to r in occ) return false
            return true
        }
        val spot: Triple<Int, Int, Int>? = when {
            fits(w.page, w.col, w.row) ->
                Triple(w.page, w.col, w.row)
            else -> {
                val occ = occupiedCells(pinnedApps, placedWidgets,
                    w.page, gridCols, gridRows,
                    exceptWidgetId = widgetId,
                    reservedCells = clockCells(w.page, gridCols, gridRows))
                nearestFreeCell(occ, gridCols, gridRows,
                    w.col.coerceAtLeast(0), w.row.coerceAtLeast(0),
                    nc, nr)?.let { Triple(w.page, it.first, it.second) }
                    ?: overflowPage()?.let { np ->
                        Triple(np, 0,
                            if (np == clockPage)
                                (clockRow + 2).coerceAtMost(
                                    (gridRows - nr).coerceAtLeast(0))
                            else 0) }
            }
        }
        if (spot == null) return false
        if (spot.first != w.page)
            requestOverflowJump(w.page, spot.first)
        placedWidgets = placedWidgets.map {
            if (it.widgetId == widgetId) it.copy(
                page = spot.first, cols = nc, rows = nr,
                col = spot.second, row = spot.third,
                scalePct = (scalePct ?: it.scalePct)
                    .coerceIn(50, 200),
                nativeCols = nativeCols ?: it.nativeCols,
                nativeRows = nativeRows ?: it.nativeRows)
            else it }
        saveWidgets()
        return true
    }
    /** v57 (Barney): custom widget scale-up. The native span
     *  stays what the provider supports; the footprint grows
     *  to hold the scaled content (1x2 at 200% = 2x4). Same
     *  validated placement as resize: current cell, nearest
     *  free slot, overflow page, else keep the old scale. */
    fun scaleWidget(widgetId: Int, scalePct: Int,
                    gridCols: Int = 8, gridRows: Int = 8): Boolean {
        val w = placedWidgets.firstOrNull {
            it.widgetId == widgetId } ?: return false
        val pct = scalePct.coerceIn(50, 200)
        if (pct == w.scalePct) return true
        val nativeCols = placedNativeCols(w)
        val nativeRows = placedNativeRows(w)
        return resizeWidget(widgetId,
            widgetScaledSpan(nativeCols, pct),
            widgetScaledSpan(nativeRows, pct),
            gridCols, gridRows, scalePct = pct,
            nativeCols = nativeCols,
            nativeRows = nativeRows)
    }
    /** v13 widget drag: reorder within its page by [steps] places. */
    fun moveWidget(widgetId: Int, steps: Int) {
        if (steps == 0) return
        val page = placedWidgets.firstOrNull { it.widgetId == widgetId }?.page ?: return
        val onPage = placedWidgets.filter { it.page == page }.toMutableList()
        val from = onPage.indexOfFirst { it.widgetId == widgetId }; if (from < 0) return
        val to = (from + steps).coerceIn(0, onPage.lastIndex); if (to == from) return
        val item = onPage.removeAt(from); onPage.add(to, item)
        var i = 0
        placedWidgets = placedWidgets.map { if (it.page == page) onPage[i++] else it }
        saveWidgets()
    }
    /** v14: move a widget to an exact cell (collision -> nearest free). */
    fun moveWidgetToCell(widgetId: Int, page: Int, col: Int, row: Int,
                         columns: Int, rows: Int): Boolean {
        val w = placedWidgets.firstOrNull { it.widgetId == widgetId } ?: return false
        val occ = occupiedCells(pinnedApps, placedWidgets, page, columns, rows,
            exceptWidgetId = widgetId,
            reservedCells = clockCells(page, columns, rows))
        val cell = nearestFreeCell(occ, columns, rows, col, row,
            w.cols.coerceAtMost(columns), w.rows.coerceAtMost(rows))
        if (cell == null) {
            // v47: no room on this page -> new page.
            val np = overflowPage() ?: return false
            requestOverflowJump(page, np)
            placedWidgets = placedWidgets.map {
                if (it.widgetId == widgetId)
                    it.copy(page = np, col = 0, row = 0) else it }
            saveWidgets(); return true
        }
        placedWidgets = placedWidgets.map {
            if (it.widgetId == widgetId) it.copy(page = page, col = cell.first, row = cell.second)
            else it }
        saveWidgets(); return true
    }
    /** v54 widget drag (Barney: move widgets like apps): exact-cell
     *  drop. The span must fit the grid and be clear of icons,
     *  other widgets and the clock — otherwise nothing moves and
     *  the widget returns to where it was (no nearest-free
     *  surprise, never disappears or duplicates). */
    fun moveWidgetExact(widgetId: Int, page: Int, col: Int, row: Int,
                        columns: Int, rows: Int): Boolean {
        val w = placedWidgets.firstOrNull {
            it.widgetId == widgetId } ?: return false
        // v191 (audit H3): page -2 is the widgets-only
        // left page, not user page 0 — the old coerceIn
        // teleported an exact move on -2 to page 0.
        // Same special case addWidget has always had.
        val target = if (page == -2) -2 else
            page.coerceIn(0, (userPageCount - 1).coerceAtLeast(0))
        // v103: unified push — icons, other widgets and
        // the clock can all be pushed out of the span;
        // the dragged widget's vacated space is free for
        // them to land on. No plan = cancel home, the
        // widget returns to its original cell, never
        // disappears.
        val plan = planPush(pinnedApps,
            pushWidgets(target, columns, rows), target,
            columns, rows, col, row, w.cols, w.rows,
            exceptWidgetId = widgetId) ?: return false
        applyPushPlan(plan, target)
        placedWidgets = placedWidgets.map {
            if (it.widgetId == widgetId)
                it.copy(page = target, col = col, row = row) else it }
        saveWidgets(); return true
    }
    /** v54 clock drag: full-width 2-row block to an exact row on a
     *  page. v103: pushes icons/widgets out of its rows
     *  like any widget (unified planner). */
    fun moveClockExact(page: Int, row: Int,
                       columns: Int, rows: Int): Boolean {
        if (!showClock) return false
        // v191 (audit H3): -2 special case, as in
        // moveWidgetExact / addWidget.
        val target = if (page == -2) -2 else
            page.coerceIn(0, (userPageCount - 1).coerceAtLeast(0))
        val plan = planPush(pinnedApps,
            pushWidgets(target, columns, rows), target,
            columns, rows, 0, row, columns, 2,
            exceptWidgetId = WidgetDragState.CLOCK_ID)
            ?: return false
        applyPushPlan(plan, target)
        updateClockPlacement(target, row); return true
    }
    fun moveWidgetToPage(widgetId: Int, page: Int) {
        placedWidgets = placedWidgets.map {
            if (it.widgetId == widgetId) it.copy(page = page, col = -1, row = -1) else it }
        saveWidgets()
    }
}


/** v10 colour schemes. "duo" = the current translucent near-black/white
 *  style, kept as default. Applied to sheets/dialogs, search, settings,
 *  island and dock tints (home text over the wallpaper stays white with
 *  the readability scrim, so a light scheme does not wash out on a dark
 *  wallpaper). */
/** v103 (Barney): handles follow the SYSTEM scheme
 *  (immersive over other apps) — light system, lighter
 *  handle; dark system, darker. Dark appearance is
 *  EXACTLY as before: when system and Boo(k) theme
 *  agree, the theme colours are used untouched. Only
 *  a disagreement (forced dark theme on a light
 *  system, or vice versa) swaps to the matching
 *  neutral. Applies to taskbar trigger handle,
 *  Library handles and the capsule pancake sliver,
 *  home and overlay alike. Pure kind, tested. */
enum class HandlePaletteKind { Theme, ForcedLight, ForcedDark }
fun handlePaletteKind(systemDark: Boolean,
                      themeIsLight: Boolean): HandlePaletteKind =
    // v118 (light scheme on dark wallpaper/system:
    // handle rendered dark, mismatching white
    // tiles): handle follows the Boo(k) scheme,
    // not the system — light scheme, light handle
    // with dark glyph, readable on dark surfaces;
    // dark scheme unchanged.
    HandlePaletteKind.Theme
/** v123 (Barney/David screenshot: grey handle
 *  standing out on white Google): trigger handle
 *  over another app follows that app's lightness,
 *  like light system mode — light app, light
 *  handle with dark dots; dark app, dark handle.
 *  Unknown app lightness keeps the theme palette
 *  (v118 light-scheme behaviour on home/Library
 *  is untouched: only the over-app trigger passes
 *  appIsLight). Pure, tested. */
fun handlePaletteOverApp(themeIsLight: Boolean,
        appIsLight: Boolean?): HandlePaletteKind =
    when {
        appIsLight == null -> HandlePaletteKind.Theme
        appIsLight && !themeIsLight ->
            HandlePaletteKind.ForcedLight
        !appIsLight && themeIsLight ->
            HandlePaletteKind.ForcedDark
        else -> HandlePaletteKind.Theme
    }
/** Relative luminance of an ARGB colour, 0..1.
 *  Pure. */
fun colourLuminance(argb: Int): Float {
    fun lin(c: Int): Float {
        val v = c / 255f
        return if (v <= 0.03928f) v / 12.92f
        else Math.pow(((v + 0.055f) / 1.055f)
            .toDouble(), 2.4).toFloat() }
    return 0.2126f * lin((argb shr 16) and 0xFF) +
        0.7152f * lin((argb shr 8) and 0xFF) +
        0.0722f * lin(argb and 0xFF)
}
/** Light/dark verdict for an app background
 *  colour; mid tones and translucent colours are
 *  honestly unknown (null -> theme palette). */
fun appBackgroundIsLight(argb: Int?): Boolean? {
    if (argb == null) return null
    if (((argb ushr 24) and 0xFF) < 128) return null
    val lum = colourLuminance(argb)
    return when {
        lum >= 0.55f -> true
        lum <= 0.18f -> false
        else -> null }
}
fun handleFillColor(theme: DuoTheme,
                    systemDark: Boolean,
                    appIsLight: Boolean? = null): Color =
    when (if (appIsLight == null)
            handlePaletteKind(systemDark, theme.isLight)
          else handlePaletteOverApp(theme.isLight,
            appIsLight)) {
        HandlePaletteKind.Theme -> theme.dockBg
        HandlePaletteKind.ForcedLight -> Color.White
        HandlePaletteKind.ForcedDark -> Color(0xFF1A1A1C)
    }
fun handleGlyphColor(theme: DuoTheme,
                     systemDark: Boolean,
                     appIsLight: Boolean? = null): Color =
    when (if (appIsLight == null)
            handlePaletteKind(systemDark, theme.isLight)
          else handlePaletteOverApp(theme.isLight,
            appIsLight)) {
        HandlePaletteKind.Theme -> theme.onSheet
        HandlePaletteKind.ForcedLight -> Color(0xFF1C1C1E)
        HandlePaletteKind.ForcedDark -> Color.White
    }
fun pancakeFillColor(theme: DuoTheme,
                     systemDark: Boolean): Color =
    when (handlePaletteKind(systemDark, theme.isLight)) {
        HandlePaletteKind.Theme -> theme.islandBg
        HandlePaletteKind.ForcedLight -> Color.White
        HandlePaletteKind.ForcedDark -> Color.Black
    }
fun pancakeGlyphColor(theme: DuoTheme,
                      systemDark: Boolean): Color =
    when (handlePaletteKind(systemDark, theme.isLight)) {
        HandlePaletteKind.Theme -> theme.onIsland
        HandlePaletteKind.ForcedLight -> Color(0xFF1C1C1E)
        HandlePaletteKind.ForcedDark -> Color.White
    }

@Immutable
data class DuoTheme(
    val sheet: Color, val sheetSolid: Color, val onSheet: Color,
    val accent: Color, val onAccent: Color, val link: Color,
    val dockBg: Color, val islandBg: Color, val onIsland: Color,
    val searchBarBg: Color, val chipBg: Color,
    val chipSelectedBg: Color, val chipSelectedFg: Color,
    val border: Color, val gradientTop: Color, val gradientBottom: Color,
    val isLight: Boolean = false,
    // v11: scheme applies to the WHOLE launcher, not just settings —
    // home clock/text, library tiles, icon wells, page dots and the
    // wallpaper scrim all take these.
    val homeText: Color = Color.White,
    val homeDim: Color = Color.White.copy(alpha = .68f),
    val tileBg: Color = Color(0xFF454552).copy(alpha = .46f),
    val tileCellBg: Color = Color(0xFF555562).copy(alpha = .50f),
    val iconBg: Color = Color(0xFF4A4A58).copy(alpha = .50f),
    val scrimTop: Color = Color.Black.copy(alpha = .34f),
    val scrimMid: Color = Color.Black.copy(alpha = .18f),
    val scrimBottom: Color = Color.Black.copy(alpha = .42f),
    // v19: secondary accent for gradients (search, chips, edit bars)
    // so surfaces are not flat grey.
    val accent2: Color = Color(0xFF00C2A8),
    // v54: Material You notification-dot colour, from the chosen
    // palette (system dynamic or seed), light/dark aware.
    val materialYouDot: Color = Color(0xFF7C8CFF),
    // v56 Frosted Glass: matte translucent surfaces + fine
    // border over a system-blurred wallpaper backdrop (window
    // blur behind; graceful fallback where OEM ignores it).
    // Ids stay glass* so v55 selections migrate as-is.
    val glass: Boolean = false,
    val glassLight: Boolean = false,
    // v70: text ON element surfaces (Library/search tiles),
    // as opposed to homeText which sits on the wallpaper.
    // The background-tint slider flips homeText for
    // contrast; tileText stays with the surface family so
    // labels inside tiles never blend into the tile.
    val tileText: Color = Color.White,
    // v70: shadow for text over the wallpaper, set only
    // when the user moves the tint slider into the
    // clear/mid zone (transparent = current look).
    val homeShadow: Color = Color.Transparent
)

/** v92 (Barney): clickable cards nested inside a
 *  settings card/section used the SAME chipBg as the
 *  outer frame, so they blended into it (Customise/
 *  Reset dock). Nested cards get a distinct surface:
 *  chipBg lifted toward the text colour, readable in
 *  light and dark themes alike. */
/** v118: Library label colour follows the sheet
 *  surface luminance. Light scheme: labels sit
 *  on the sheet backdrop (see AppLibraryPage),
 *  so onSheet; dark schemes keep homeText over
 *  the wallpaper exactly as before. */
val DuoTheme.libraryLabelColor: Color
    get() = if (labelDarkOnSurfaceLuminance(
            sheetSolid.luminance())) onSheet
        else homeText
val DuoTheme.libraryDimColor: Color
    get() = if (labelDarkOnSurfaceLuminance(
            sheetSolid.luminance()))
        onSheet.copy(alpha = .66f) else homeDim

val DuoTheme.nestedCardBg: Color
    get() = onSheet.copy(alpha = .09f)
        .compositeOver(chipBg)
val DuoTheme.nestedSectionBg: Color
    get() = onSheet.copy(alpha = .045f)
        .compositeOver(chipBg)

/** v70 (Barney): background tint slider, white <-> clear
 *  <-> black, replacing v69's fixed Light Clear variants.
 *  tint -1 = strongest white wash, 0 = clear (wallpaper
 *  true colours), +1 = strongest black tint. Null (never
 *  moved the slider) keeps each scheme's designed scrim,
 *  so nobody's look changes until they choose. */
fun tintScrimAlphas(tint: Float): Triple<Float, Float, Float> {
    val k = kotlin.math.abs(tint.coerceIn(-1f, 1f))
    return Triple(k * 0.50f, k * 0.30f, k * 0.60f)
}

/** 0 = dark home text (strong white tint), 1 = white home
 *  text (clear through black tint); smooth between so
 *  dragging the slider never pops the clock/labels. */
fun tintHomeTextFactor(tint: Float): Float {
    val t = tint.coerceIn(-1f, 1f)
    val x = ((t + 0.45f) / 0.35f).coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

/** Slider position that reproduces a scheme's designed
 *  scrim, for display before the user first moves it. */
fun defaultBackgroundTint(theme: DuoTheme): Float {
    val bottom = theme.scrimBottom
    if (bottom.alpha <= 0.01f) return 0f
    val strength = (bottom.alpha / 0.60f).coerceIn(0f, 1f)
    val lum = 0.299f * bottom.red + 0.587f * bottom.green +
        0.114f * bottom.blue
    return if (lum > 0.5f) -strength else strength
}

private fun lerpColor(a: Color, b: Color, f: Float): Color =
    Color(a.red + (b.red - a.red) * f,
        a.green + (b.green - a.green) * f,
        a.blue + (b.blue - a.blue) * f,
        a.alpha + (b.alpha - a.alpha) * f)

/** Apply an explicit tint over a scheme: scrim colour/
 *  strength, home text auto-contrast, and a text shadow
 *  in the clear/mid zone so text never blends into the
 *  wallpaper. Element surfaces (dock/Library/search/
 *  settings/capsule) keep their scheme colours. */
fun applyBackgroundTint(theme: DuoTheme, tint: Float): DuoTheme {
    val t = tint.coerceIn(-1f, 1f)
    val (top, mid, bottom) = tintScrimAlphas(t)
    val scrim = if (t < 0f) Color.White else Color.Black
    val f = tintHomeTextFactor(t)
    val homeText = lerpColor(Color(0xFF1C1C1E), Color.White, f)
    // Shadow strongest at clear, gone once the tint itself
    // guarantees contrast; colour opposes the text.
    val shadowK = 1f - ((kotlin.math.abs(t) - 0.25f) / 0.35f)
        .coerceIn(0f, 1f)
    val shadow = lerpColor(Color.White, Color.Black, f)
        .copy(alpha = 0.55f * shadowK)
    return theme.copy(
        scrimTop = scrim.copy(alpha = top),
        scrimMid = scrim.copy(alpha = mid),
        scrimBottom = scrim.copy(alpha = bottom),
        homeText = homeText,
        homeDim = homeText.copy(alpha = 0.66f + 0.12f * f),
        homeShadow = shadow)
}
fun duoTheme(id: String, dynamic: ColorScheme? = null,
             elementDarkness: Float = 0f,
             materialYouPalette: String = "system",
             materialYouDark: Boolean = true,
             systemDark: Boolean = true,
             backgroundTint: Float? = null,
             themeMode: String = "system",
             reduceTransparency: Boolean = false): DuoTheme {
    // v55: "glass" follows the system light/dark setting.
    // v70: v69 Light Clear ids map onto their base scheme;
    // Prefs migration turns them into tint 0.
    // v215 (theme parity, merged union): "book" is the
    // Browser's Boo(k) scheme, adopted by the Launcher —
    // its dark/light follows the Appearance control
    // (themeMode: system / light / dark), exactly as in
    // the Browser.
    val resolvedId = when (id) {
        "glass" -> if (systemDark) "glassdark" else "glasslight"
        "lightclear" -> "light"
        "glasslightclear" -> "glasslight"
        "book" -> when (themeMode) {
            "light" -> "booklight"
            "dark" -> "bookdark"
            else -> if (systemDark) "bookdark"
                else "booklight" }
        else -> id }
    // v54: dot colour always follows the Material You palette in
    // force, whatever the launcher scheme — the dot style option
    // decides whether it is used. Button/surface colours are
    // untouched (v46 uniformity rule).
    val seed = materialYouSeed(materialYouPalette)
    val dot = when {
        seed != null -> Color(
            materialYouTones(seed, materialYouDark).primary)
        dynamic != null -> dynamic.primary
        else -> Color(0xFF7C8CFF)
    }
    val base = duoThemeBase(resolvedId, dynamic)
        .copy(materialYouDot = dot)
    // v215 (theme parity): Reduce transparency
    // (Accessibility, default off) raises the
    // over-content surfaces to near-opaque so text
    // never sits on a see-through surface. The
    // capsule island is already forced opaque below
    // and is not touched here.
    val opaqued = if (reduceTransparency) base.copy(
        sheet = base.sheet.copy(alpha =
            base.sheet.alpha.coerceAtLeast(0.97f)),
        dockBg = base.dockBg.copy(alpha =
            base.dockBg.alpha.coerceAtLeast(0.97f)),
        searchBarBg = base.searchBarBg.copy(alpha =
            base.searchBarBg.alpha.coerceAtLeast(0.97f)),
        chipBg = base.chipBg.copy(alpha =
            base.chipBg.alpha.coerceAtLeast(0.97f)),
        tileBg = base.tileBg.copy(alpha =
            base.tileBg.alpha.coerceAtLeast(0.97f)),
        tileCellBg = base.tileCellBg.copy(alpha =
            base.tileCellBg.alpha.coerceAtLeast(0.97f)),
        iconBg = base.iconBg.copy(alpha =
            base.iconBg.alpha.coerceAtLeast(0.97f)))
        else base
    val tinted = if (backgroundTint != null)
        applyBackgroundTint(opaqued, backgroundTint)
        else opaqued
    // v175 (Barney: make it solid background): the
    // capsule OVERRIDES theme transparency. Every
    // scheme's islandBg is translucent by design
    // (duo/glasslight .88, glassdark .82, others
    // .96-.97) — that .88 is exactly the bleed
    // measured in Barney's screenshots. Whatever
    // scheme / tint / darkness the user picked,
    // the capsule surface colour leaves duoTheme
    // at alpha exactly 1. Other surfaces keep
    // their designed translucency untouched.
    val solidIsland = tinted.copy(
        islandBg = tinted.islandBg.copy(alpha = 1f))
    if (elementDarkness <= 0.01f) return solidIsland
    // v14 element darkness: subtly darken dock / library tiles / search /
    // island (not AMOLED — capped at 0.6, alpha preserved so translucency
    // over the wallpaper stays).
    val k = elementDarkness.coerceIn(0f, 0.6f)
    fun d(c: Color) = Color(c.red * (1 - k), c.green * (1 - k),
        c.blue * (1 - k), c.alpha)
    return solidIsland.copy(dockBg = d(tinted.dockBg),
        // v175: darkness may darken the capsule
        // colour, never re-translucent it.
        islandBg = d(tinted.islandBg).copy(alpha = 1f),
        searchBarBg = d(tinted.searchBarBg),
        tileBg = d(tinted.tileBg),
        tileCellBg = d(tinted.tileCellBg),
        iconBg = d(tinted.iconBg),
        chipBg = d(tinted.chipBg))
}
private fun duoThemeBase(id: String, dynamic: ColorScheme? = null): DuoTheme = when {
    // v11 Material You: colours come from the system dynamic palette
    // (wallpaper-derived on One UI), mapped onto every launcher surface.
    id == "materialyou" && dynamic != null -> {
        val light = dynamic.background.luminance() > 0.5f
        DuoTheme(
            sheet = dynamic.surface.copy(alpha = .96f), sheetSolid = dynamic.surface,
            onSheet = dynamic.onSurface, accent = dynamic.primary, onAccent = dynamic.onPrimary,
            link = dynamic.primary,
            dockBg = dynamic.primaryContainer.copy(alpha = .88f),
            islandBg = dynamic.surfaceContainerHigh.copy(alpha = .97f), onIsland = dynamic.onSurface,
            searchBarBg = dynamic.surface.copy(alpha = .97f),
            chipBg = dynamic.surfaceContainerHigh.copy(alpha = .96f),
            chipSelectedBg = dynamic.primary, chipSelectedFg = dynamic.onPrimary,
            border = dynamic.outline.copy(alpha = .45f),
            gradientTop = dynamic.surfaceContainer, gradientBottom = dynamic.background,
            isLight = light,
            homeText = dynamic.onSurface, homeDim = dynamic.onSurface.copy(alpha = .68f),
            tileText = dynamic.onSurface,
            tileBg = dynamic.primaryContainer.copy(alpha = .82f),
            tileCellBg = dynamic.surface.copy(alpha = .92f),
            iconBg = dynamic.primaryContainer.copy(alpha = .72f),
            scrimTop = dynamic.background.copy(alpha = .42f),
            scrimMid = dynamic.background.copy(alpha = .24f),
            scrimBottom = dynamic.background.copy(alpha = .52f))
    }
    id == "amoled" -> DuoTheme(
        sheet = Color.Black.copy(alpha = .97f), sheetSolid = Color.Black, onSheet = Color.White,
        accent = Color.White, onAccent = Color.Black, link = Color(0xFF8AB4F8),
        dockBg = Color(0xFF1A1A1C).copy(alpha = .92f), islandBg = Color.Black, onIsland = Color.White,
        searchBarBg = Color.Black.copy(alpha = .96f), chipBg = Color(0xFF26262A),
        chipSelectedBg = Color.White, chipSelectedFg = Color.Black,
        border = Color.White.copy(alpha = .18f),
        gradientTop = Color.Black, gradientBottom = Color.Black)
    // v70: the white wash is the tint slider's job now
    // (default position reproduces this scrim exactly).
    id == "light" -> DuoTheme(
        sheet = Color.White.copy(alpha = .94f), sheetSolid = Color(0xFFF7F7F8), onSheet = Color(0xFF1C1C1E),
        accent = Color(0xFF0B57D0), onAccent = Color.White, link = Color(0xFF0B57D0),
        dockBg = Color.White.copy(alpha = .92f), islandBg = Color.White.copy(alpha = .96f),
        onIsland = Color(0xFF1C1C1E),
        searchBarBg = Color.White.copy(alpha = .97f), chipBg = Color(0xFFE9EAF0),
        chipSelectedBg = Color(0xFF1C1C1E), chipSelectedFg = Color.White,
        border = Color.Black.copy(alpha = .14f),
        gradientTop = Color(0xFFEEF1F6), gradientBottom = Color(0xFFDDE3EC), isLight = true,
        homeText = Color(0xFF1C1C1E),
        homeDim = Color(0xFF1C1C1E).copy(alpha = .66f),
        tileText = Color(0xFF1C1C1E),
        tileBg = Color.White.copy(alpha = .90f), tileCellBg = Color.White.copy(alpha = .94f),
        iconBg = Color.White.copy(alpha = .88f),
        scrimTop = Color.White.copy(alpha = .40f),
        scrimMid = Color.White.copy(alpha = .22f),
        scrimBottom = Color.White.copy(alpha = .48f))
    id == "blue" -> DuoTheme(
        sheet = Color(0xFF0E1626).copy(alpha = .95f), sheetSolid = Color(0xFF0E1626), onSheet = Color.White,
        accent = Color(0xFF4DA3FF), onAccent = Color(0xFF04101F), link = Color(0xFF8AB4F8),
        dockBg = Color(0xFF13263F).copy(alpha = .94f), islandBg = Color(0xFF0A1220).copy(alpha = .96f),
        onIsland = Color.White,
        searchBarBg = Color(0xFF0A1424).copy(alpha = .97f), chipBg = Color(0xFF1B3350),
        chipSelectedBg = Color(0xFF4DA3FF), chipSelectedFg = Color(0xFF04101F),
        border = Color(0xFF4DA3FF).copy(alpha = .32f),
        gradientTop = Color(0xFF101B30), gradientBottom = Color(0xFF070D18),
        tileBg = Color(0xFF16293F).copy(alpha = .92f), iconBg = Color(0xFF1B3350).copy(alpha = .88f),
        scrimTop = Color(0xFF070D18).copy(alpha = .40f), scrimMid = Color(0xFF070D18).copy(alpha = .22f),
        scrimBottom = Color(0xFF070D18).copy(alpha = .50f))
    id == "darker" -> DuoTheme( // v14 Boo(k) Darker: elements a shade darker, not AMOLED
        sheet = Color(0xFF0E0E10).copy(alpha = .96f), sheetSolid = Color(0xFF0E0E10),
        onSheet = Color.White,
        accent = Color.White, onAccent = Color.Black, link = Color(0xFF8AB4F8),
        dockBg = Color(0xFF17171A).copy(alpha = .94f), islandBg = Color.Black.copy(alpha = .97f),
        onIsland = Color.White,
        searchBarBg = Color.Black.copy(alpha = .96f), chipBg = Color(0xFF232327),
        chipSelectedBg = Color.White, chipSelectedFg = Color.Black,
        border = Color.White.copy(alpha = .13f),
        gradientTop = Color(0xFF0E1219), gradientBottom = Color(0xFF07090E),
        tileBg = Color(0xFF1C1C20).copy(alpha = .92f), tileCellBg = Color(0xFF26262B).copy(alpha = .94f),
        iconBg = Color(0xFF232327).copy(alpha = .90f))
    id == "glassdark" -> DuoTheme( // v56 Frosted Glass Dark (matte)
        sheet = Color(0xFF26282E).copy(alpha = .78f),
        sheetSolid = Color(0xFF23252B).copy(alpha = .94f),
        onSheet = Color.White,
        accent = Color(0xFF7C8CFF), onAccent = Color.White,
        link = Color(0xFF9DB4FF),
        dockBg = Color(0xFF2B2D33).copy(alpha = .72f),
        islandBg = Color(0xFF1E2025).copy(alpha = .82f),
        onIsland = Color.White,
        searchBarBg = Color(0xFF2B2D33).copy(alpha = .76f),
        chipBg = Color(0xFF33353C).copy(alpha = .72f),
        chipSelectedBg = Color(0xFF7C8CFF),
        chipSelectedFg = Color.White,
        border = Color.White.copy(alpha = .18f),
        gradientTop = Color(0xFF14161B).copy(alpha = .72f),
        gradientBottom = Color(0xFF0C0E12).copy(alpha = .80f),
        homeText = Color.White,
        homeDim = Color.White.copy(alpha = .78f),
        tileBg = Color(0xFF2B2D33).copy(alpha = .66f),
        tileCellBg = Color(0xFF33353C).copy(alpha = .70f),
        iconBg = Color(0xFF3A3C44).copy(alpha = .72f),
        scrimTop = Color.Black.copy(alpha = .30f),
        scrimMid = Color.Black.copy(alpha = .16f),
        scrimBottom = Color.Black.copy(alpha = .36f),
        glass = true, glassLight = false)
    id == "glasslight" -> DuoTheme( // v56 Frosted Glass Light (matte)
        sheet = Color(0xFFF4F4F6).copy(alpha = .82f),
        sheetSolid = Color(0xFFF7F7F9).copy(alpha = .96f),
        onSheet = Color(0xFF1C1C1E),
        accent = Color(0xFF0B57D0), onAccent = Color.White,
        link = Color(0xFF0B57D0),
        dockBg = Color(0xFFF2F2F4).copy(alpha = .78f),
        islandBg = Color(0xFFF7F7F9).copy(alpha = .88f),
        onIsland = Color(0xFF1C1C1E),
        searchBarBg = Color(0xFFF4F4F6).copy(alpha = .84f),
        chipBg = Color(0xFFE9E9ED).copy(alpha = .82f),
        chipSelectedBg = Color(0xFF1C1C1E),
        chipSelectedFg = Color.White,
        border = Color.Black.copy(alpha = .12f),
        gradientTop = Color(0xFFEEF0F3).copy(alpha = .78f),
        gradientBottom = Color(0xFFDEE1E7).copy(alpha = .84f),
        isLight = true,
        homeText = Color(0xFF1C1C1E),
        homeDim = Color(0xFF1C1C1E).copy(alpha = .72f),
        tileText = Color(0xFF1C1C1E),
        tileBg = Color(0xFFF2F2F4).copy(alpha = .74f),
        tileCellBg = Color(0xFFF7F7F9).copy(alpha = .80f),
        iconBg = Color.White.copy(alpha = .82f),
        scrimTop = Color.White.copy(alpha = .46f),
        scrimMid = Color.White.copy(alpha = .28f),
        scrimBottom = Color.White.copy(alpha = .52f),
        glass = true, glassLight = true)
    id == "bookdark" -> DuoTheme( // v215: the Browser's Boo(k) scheme, dark
        // (palette from the Browser's book scheme: bg
        // #0D0F1A, surface #171A2B, surfaceVariant
        // #1F2338, primary #A2A8FF, onPrimary #16182B,
        // primaryContainer #2D338A, onSurface #E0E3FF).
        sheet = Color(0xFF171A2B).copy(alpha = .97f), sheetSolid = Color(0xFF171A2B),
        onSheet = Color(0xFFE0E3FF),
        accent = Color(0xFFA2A8FF), onAccent = Color(0xFF16182B), link = Color(0xFFA2A8FF),
        dockBg = Color(0xFF1F2338).copy(alpha = .92f), islandBg = Color(0xFF0D0F1A).copy(alpha = .97f),
        onIsland = Color(0xFFE0E3FF),
        searchBarBg = Color(0xFF171A2B).copy(alpha = .97f), chipBg = Color(0xFF1F2338),
        chipSelectedBg = Color(0xFF2D338A), chipSelectedFg = Color(0xFFE0E3FF),
        border = Color(0xFFA2A8FF).copy(alpha = .25f),
        gradientTop = Color(0xFF141828), gradientBottom = Color(0xFF0D0F1A),
        tileBg = Color(0xFF1F2338).copy(alpha = .92f), tileCellBg = Color(0xFF171A2B).copy(alpha = .94f),
        iconBg = Color(0xFF1F2338).copy(alpha = .88f),
        scrimTop = Color(0xFF0D0F1A).copy(alpha = .40f), scrimMid = Color(0xFF0D0F1A).copy(alpha = .22f),
        scrimBottom = Color(0xFF0D0F1A).copy(alpha = .50f))
    id == "booklight" -> DuoTheme( // v215: the Browser's Boo(k) scheme, light
        // (bg #F6F7FB, surface #FFFFFF, surfaceVariant
        // #EEF0F7, primary #474ED1).
        sheet = Color.White.copy(alpha = .94f), sheetSolid = Color.White,
        onSheet = Color(0xFF1B1E2E),
        accent = Color(0xFF474ED1), onAccent = Color.White, link = Color(0xFF474ED1),
        dockBg = Color.White.copy(alpha = .92f), islandBg = Color.White.copy(alpha = .96f),
        onIsland = Color(0xFF1B1E2E),
        searchBarBg = Color.White.copy(alpha = .97f), chipBg = Color(0xFFEEF0F7),
        chipSelectedBg = Color(0xFF474ED1), chipSelectedFg = Color.White,
        border = Color(0xFF474ED1).copy(alpha = .22f),
        gradientTop = Color(0xFFEEF0F7), gradientBottom = Color(0xFFF6F7FB), isLight = true,
        homeText = Color(0xFF1B1E2E),
        homeDim = Color(0xFF1B1E2E).copy(alpha = .66f),
        tileText = Color(0xFF1B1E2E),
        tileBg = Color.White.copy(alpha = .90f), tileCellBg = Color(0xFFEEF0F7).copy(alpha = .94f),
        iconBg = Color(0xFFEEF0F7).copy(alpha = .88f),
        scrimTop = Color.White.copy(alpha = .40f),
        scrimMid = Color.White.copy(alpha = .22f),
        scrimBottom = Color.White.copy(alpha = .48f))
    else -> DuoTheme( // "duo" default: original TRANSLUCENT Boo(k) Dark
        // (v16: v15's more-opaque surfaces made the dock/Library look
        // near-black over a dark wallpaper without Barney choosing it)
        sheet = Color(0xFF262A3D).copy(alpha = .82f), sheetSolid = Color(0xFF1B1E2E), onSheet = Color.White,
        accent = Color(0xFF7C8CFF), onAccent = Color.White, link = Color(0xFF9DB4FF),
        // v17: reference look Barney pointed at (8371) — pale borders,
        // genuinely translucent dock/Library over the wallpaper, not
        // the near-black slab v15/v16 drifted to.
        dockBg = Color(0xFF454552).copy(alpha = .46f), islandBg = Color(0xFF101014).copy(alpha = .88f),
        onIsland = Color.White,
        searchBarBg = Color(0xFF2E3350).copy(alpha = .78f), chipBg = Color(0xFF3A4066).copy(alpha = .62f),
        chipSelectedBg = Color(0xFF7C8CFF), chipSelectedFg = Color.White,
        border = Color.White.copy(alpha = .38f),
        gradientTop = Color(0xFF141A26), gradientBottom = Color(0xFF0B0E14))
}
val LocalDuoTheme = compositionLocalOf { duoTheme("duo") }

/** v70: default text style carrying the wallpaper-text
 *  shadow (transparent unless the tint slider is in the
 *  clear/mid zone). Shadow colour opposes home text, so
 *  on opaque surfaces it is invisible; over the wallpaper
 *  it keeps clock/labels/Discover headings readable. */
@Composable
fun homeTextStyle(theme: DuoTheme): TextStyle =
    androidx.compose.material3.LocalTextStyle.current.copy(
        shadow = if (theme.homeShadow.alpha > 0.01f)
            androidx.compose.ui.graphics.Shadow(
                theme.homeShadow, Offset(0f, 1.5f), 4f)
            else null)
/** v19 tasteful colour palette for chips/sections (categories,
 *  settings shortcuts, search sections) — replaces flat grey. */
fun bookTint(label: String): Color {
    // v19 palette, restored in v21 (Barney: the v20 multicolour
    // change looked worse; the v19 indigo/teal scheme stays).
    val palette = listOf(
        Color(0xFF7C8CFF), Color(0xFF00C2A8), Color(0xFF9B7CFF),
        Color(0xFF4DA3FF), Color(0xFFFF5B8D), Color(0xFFFFB454),
        Color(0xFF2FB9E8), Color(0xFF66BB6A))
    return palette[(label.hashCode() and Int.MAX_VALUE) % palette.size]
}
fun bookGradient(theme: DuoTheme): Brush = Brush.linearGradient(
    listOf(theme.accent.copy(alpha = .26f),
        theme.accent2.copy(alpha = .20f),
        theme.accent.copy(alpha = .08f)))
/** v19 indigo -> teal accent gradient, restored in v21 in place of
 *  v20's multicoloured AI gradient (selected search-mode button,
 *  suggestion chips, search sheet/bar borders, Done). */
fun accentGradient(theme: DuoTheme, alpha: Float = 1f): Brush =
    Brush.linearGradient(listOf(
        theme.accent.copy(alpha = alpha),
        theme.accent2.copy(alpha = alpha)))
/** v15.1: notification-dot style, provided by every activity root from
 *  the shared Prefs so AppIcon/FolderIcon can badge themselves. */
val LocalNotificationDotStyle = compositionLocalOf { "red" }
/** v24 AI purple: suggested-app marker/frame + Boo(k) Search
 *  button only. v26 (Barney): use the LIGHTER App Library
 *  Suggested purple — that ring/badge is theme.accent, 0xFF7C8CFF
 *  in Boo(k) Dark — not the darker 0xFF7C5CFF dock/search had. */
val BookAiPurple = Color(0xFF7C8CFF)
fun duoColorScheme(t: DuoTheme) = if (t.isLight) lightColorScheme(
    primary = t.accent, onPrimary = t.onAccent, secondary = t.accent, onSecondary = t.onAccent,
    surface = t.sheetSolid, onSurface = t.onSheet, surfaceVariant = t.sheetSolid,
    onSurfaceVariant = t.onSheet.copy(alpha = .72f), background = t.gradientBottom,
    onBackground = t.onSheet, outline = t.border
) else darkColorScheme(
    primary = t.accent, onPrimary = t.onAccent, secondary = t.accent, onSecondary = t.onAccent,
    surface = t.sheetSolid, onSurface = t.onSheet, surfaceVariant = t.sheetSolid,
    onSurfaceVariant = t.onSheet.copy(alpha = .72f), background = t.gradientBottom,
    onBackground = t.onSheet, outline = t.border
)
// v215 (theme parity audit L1): the legacy
// colourSchemeOptions list was removed — it had no
// call sites and its names/order contradicted the
// ThemeChooser cards, which are the single source.

class MainActivity : ComponentActivity() {
    /** v13 cover portrait-only; v120 (David slab):
     *  a slab acts like a cover screen too. The old
     *  lock required isFoldableOrLarge(), leaving
     *  slabs UNSPECIFIED to rotate landscape. Policy
     *  now lives in launcherRequestedOrientation:
     *  < 600dp display (slab/cover) portrait, inner
     *  foldable/tablet free, multi-window unforced. */
    private fun applyCoverOrientationLock() =
        applyLauncherOrientation(this)
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyCoverOrientationLock()
    }
    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean,
                                          newConfig: Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        applyCoverOrientationLock()
    }
    // v6 widget hosting. Host id is arbitrary but must stay stable so bound
    // widget ids survive restarts.
    val widgetHost: AppWidgetHost by lazy { BookWidgetHost(this, 1024) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // v32.1: onCreate fully guarded. Any failure here records
        // the crash, arms safe mode and opens the separate plain
        // SafeActivity instead of crash-looping with only a toast.
        try { onCreateGuarded(savedInstanceState) }
        catch (e: Throwable) {
            CrashGuard.recordCrash(this, e)
            try {
                startActivity(Intent(this, SafeActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK))
            } catch (e2: Throwable) { }
            finish()
        }
    }
    private fun onCreateGuarded(savedInstanceState: Bundle?) {
        applyCoverOrientationLock()
        // v31.1 safe mode: a previous uncaught crash armed this.
        // Show the crash summary instead of crash-looping as the
        // home app; "try normal launch" disarms and recreates.
        if (CrashGuard.safeModeArmed(this)) {
            // v32.1: separate minimal SafeActivity (no Compose,
            // no Prefs, opaque) — the Compose safe screen on the
            // transparent wallpaper window never visibly opened.
            startActivity(Intent(this, SafeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK))
            finish()
            return
        }
        if (intent?.getBooleanExtra("open_search", false) == true ||
            intent?.action == "com.walhsys.foldduo.action.SEARCH")
            SearchLaunchRequest.pending = true
        if (intent?.getBooleanExtra("open_island_settings", false) == true)
            SettingsLaunchRequest.pendingSection = "island/behaviour"
        handleShareIntent(intent)
        // v15 startup: shortcut publishing + receiver registration are
        // not needed for the first frame; defer past it.
        window.decorView.post { publishSearchShortcut() }
        // v7: show the system wallpaper behind the (transparent) window;
        // Compose draws a readability scrim, or the dark gradient if the
        // wallpaper toggle is off.
        // v9: edge-to-edge so WindowInsets.ime is the single source of truth
        // for keyboard height (library search bar/results sit above it
        // exactly once — no adjustPan shoving the list off the top).
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawableResource(android.R.color.transparent)
        RecentApps.init(this)
        // v62: package-change watching lives in
        // AppInventoryWatcher (registered in BookApplication).
        // The old receiver here only nulled AppCache and the
        // on-screen list never reloaded — new apps never
        // appeared in the library/search.
        val prefs = PrefsStore.get(this)
        // v219 (L6): the home-create witness — one
        // line per activity birth tying it to the
        // process token and the cache warmth, so a
        // single diagnostics paste separates
        // whole-process death, service-only restart
        // and activity-only recreation. (saved is
        // recorded for completeness; with
        // stateNotNeeded it is null on essentially
        // every recreation — proc + warmth convict.)
        HomeCreateMark.startMs =
            System.currentTimeMillis()
        HomeCreateMark.firstAppsLogged = false
        DiagLog.log(this,
            "home-create saved=" +
            (if (savedInstanceState == null) "null"
             else "bundle") +
            " proc=" + ProcessBirth.token +
            " apps=" + (AppCache.apps?.size ?: -1) +
            " feed=" + (if (feedCacheWarm(this))
                "warm" else "cold"))
        setContent {
            // v10: launcher colour scheme (Boo(k) Dark default) drives Material
            // too, so dialogs/buttons/switches match instead of purple.
            val systemDarkTheme = isSystemInDarkTheme()
            val dynamicScheme = resolveMaterialYouScheme(
                this, prefs.materialYouPalette, prefs.materialYouMode)
            val theme = remember(prefs.colourScheme, dynamicScheme,
                prefs.elementDarkness, prefs.materialYouPalette,
                    prefs.backgroundTint, prefs.themeMode,
                    prefs.reduceTransparency,
                prefs.materialYouMode, systemDarkTheme) {
                duoTheme(prefs.colourScheme, dynamicScheme,
                    prefs.elementDarkness, prefs.materialYouPalette,
                    materialYouDark(prefs.materialYouMode,
                        systemDarkTheme), systemDarkTheme,
                    backgroundTint = prefs.backgroundTint, themeMode = prefs.themeMode, reduceTransparency = prefs.reduceTransparency) }
            // v55 Frosted Glass backdrop blur (no-op otherwise).
            LaunchedEffect(theme.glass) {
                applyFrostedWindowBlur(window, theme.glass) }
            val materialScheme = remember(theme) { duoColorScheme(theme) }
            MaterialTheme(colorScheme = materialScheme,
                shapes = expressiveShapes(),
                typography = expressiveTypography()) {
                CompositionLocalProvider(LocalDuoTheme provides theme,
                        androidx.compose.ui.platform.LocalDensity provides largeTextDensity(prefs.largeText),
                        LocalIconScope provides prefs.iconScope,
                        LocalIconShape provides prefs.iconShape,
                        LocalNotificationDotStyle provides prefs.notificationDotStyle,
                        androidx.compose.material3.LocalTextStyle
                            provides homeTextStyle(theme),
                        androidx.compose.ui.platform.LocalLayoutDirection provides
                            if (I18nState.isRtl)
                                androidx.compose.ui.unit.LayoutDirection.Rtl
                            else androidx.compose.ui.unit.LayoutDirection.Ltr) {
                    LauncherRoot(prefs, widgetHost)
                }
            }
        }
    }
    override fun onNewIntent(intent: Intent) {
        // Home intent returning to the launcher: no setContent, no reload,
        // no recomposition flash (v7 blink fix) — but v14: it DOES close
        // settings/overlays and return to the home page (Barnabas: home
        // gesture inside launcher settings did nothing).
        super.onNewIntent(intent); setIntent(intent)
        InteractionGuard.clearAll() // v11: home intent resets stuck guards
        IconDragGhost.cancelSession() // v15.1: a drag never survives home
        val wantsSearch = intent.getBooleanExtra("open_search", false) ||
            intent.action == "com.walhsys.foldduo.action.SEARCH"
        val wantsIslandSettings = intent.getBooleanExtra("open_island_settings", false)
        val isShare = intent.action == Intent.ACTION_SEND
        if (wantsSearch) SearchLaunchRequest.pending = true
        if (wantsIslandSettings) SettingsLaunchRequest.pendingSection = "island/behaviour"
        if (!wantsSearch && !wantsIslandSettings && !isShare)
            HomeResetRequest.counter++
        handleShareIntent(intent)
    }

    /** v14 share-to-teach: sharing text/a link to "Teach Boo(k) an
     *  interest" learns its topics. Deliberate, one item at a time —
     *  the honest alternative to reading other apps' content. */
    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND ||
            intent.type?.startsWith("text/") != true) return
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT) ?: ""
        val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: ""
        val combined = (subject + " " + text).trim()
        if (combined.isBlank()) return
        var topics = topicsForText(combined)
        if (topics.isEmpty()) {
            val custom = (subject.ifBlank { text.lineSequence().firstOrNull() ?: "" })
                .trim().take(40)
            if (custom.isNotBlank()) topics = listOf(custom)
        }
        if (topics.isEmpty()) return
        val sp = getSharedPreferences("foldduo", MODE_PRIVATE)
        val inbox = (sp.getStringSet("outsideInterestInbox", emptySet())
            ?: emptySet()).toMutableSet()
        topics.forEach { inbox += "$it|Shared to Boo(k)" }
        sp.edit().putStringSet("outsideInterestInbox", inbox).apply()
        android.widget.Toast.makeText(this,
            tr("Interest learned") + ": " +
                topics.joinToString(", ") { tr(it) } +
                " — " + tr("manage in Discover interests"),
            android.widget.Toast.LENGTH_LONG).show()
    }

    /** v12: dynamic App Shortcut so Good Lock / One Hand Operation+ and
     *  the long-press icon menu can bind a gesture to Boo(k) Search. */
    private fun publishSearchShortcut() {
        try {
            val sm = getSystemService(ShortcutManager::class.java) ?: return
            val intent = Intent(this, SearchActivity::class.java)
                .setAction("com.walhsys.foldduo.action.SEARCH")
            val shortcut = ShortcutInfo.Builder(this, "fold_duo_search")
                .setShortLabel(tr("Boo(k) Search"))
                .setLongLabel(tr("Boo(k) Search"))
                .setIcon(Icon.createWithResource(this, R.drawable.ic_shortcut_search))
                .setIntent(intent)
                .build()
            sm.dynamicShortcuts = listOf(shortcut)
        } catch (e: Exception) { }
    }
    override fun onStart() { super.onStart(); InteractionGuard.clearAll()
        IconDragGhost.cancelSession()
        IslandState.launcherForeground.value = true
        // v39: hide the overlay NOW, not on its 400ms tick,
        // so the two capsules never overlap/flash.
        IslandOverlayService.refreshNow(this)
        if (!CrashGuard.safeModeArmed(this))
            try { widgetHost.startListening() } catch (e: Throwable) { } }
    // v40 (Barney: capsule still disappeared for a second
    // switching from the launcher onto an app). onStop was
    // too late: it fires only once the launcher window is
    // fully obscured, so the in-launcher capsule was already
    // gone before the overlay was told to show. The crossing
    // now happens at onPause — the overlay capsule (identical
    // component, identical centred position) appears over the
    // transition while the launcher is still animating out,
    // and onResume hides it again with the in-launcher
    // capsule already underneath. No appearing animation and
    // a fresh grace window are set here, at the crossing
    // itself, instead of relying on the overlay's 400ms tick
    // noticing the change. Multi-window is excluded: the
    // launcher is still visible beside the other app there,
    // so the in-launcher capsule stays the one on show and
    // onStop remains the crossing.
    override fun onPause() {
        if (!isInMultiWindowMode) {
            IslandState.launcherForeground.value = false
            IslandState.overlayAppearAnimated.value = false
            // v43 (Barney): capsule already live on the
            // launcher + an app opens = pancake immediately,
            // no grace window. The overlay service plays
            // the squash once over the app transition
            // (expanded / ongoing calls stay full there).
            IslandState.overlayShowUntilMs.value = 0L
            IslandOverlayService.refreshNow(this)
        }
        super.onPause()
    }
    override fun onResume() {
        super.onResume()
        IslandState.launcherForeground.value = true
        IslandOverlayService.refreshNow(this)
    }
    /** v219 (L5): memory-pressure manners — the
     *  trace found NO trim handler anywhere in the
     *  tree, so under pressure the app shed nothing
     *  and held its full footprint until chosen.
     *  The icon cache is the named target. */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        applyIconTrim(level)
    }
    override fun onStop() { IslandState.launcherForeground.value = false
        // v39: show the overlay NOW so a capsule already on
        // the launcher crosses to the app seamlessly.
        // (v40: onPause normally beat this to it; this stays
        // as the multi-window / missed-pause backup.)
        IslandOverlayService.refreshNow(this)
        try { widgetHost.stopListening() } catch (e: Throwable) { }; super.onStop() }
}

/** v7: app list/icons cached across activity recreation. Back/home used to
 *  finish+relaunch the launcher, reloading every icon = flashing blink.
 *  v62: invalidation marks dirty + bumps [generation] (observed by
 *  every surface) instead of nulling the list — the stale list
 *  stays visible during reload, and the reload actually happens.
 *  See AppInventory.kt for the watcher + fingerprint check. */
object AppCache {
    @Volatile var apps: List<AppEntry>? = null
    @Volatile var dirty: Boolean = true
    @Volatile var fingerprint: Int? = null
    var generation by mutableIntStateOf(0)
        private set
    /** Icon-style change: every icon re-decodes. */
    fun invalidate() {
        dirty = true; IconBitmapCache.clear(); generation++ }
    /** One package installed/removed/updated/enabled/disabled. */
    fun invalidatePackage(pkg: String) {
        dirty = true; IconBitmapCache.removePackage(pkg); generation++ }
    /** v63: category override changed — reload the list,
     *  keep decoded icons. */
    fun invalidateAppsOnly() { dirty = true; generation++ }
    /** v219 (L1): a context for persisting the
     *  derived-home snapshot from [store], which
     *  itself is context-free. Set by the watcher
     *  registration and BookApplication. */
    @Volatile var persistContext: Context? = null
    fun store(loaded: List<AppEntry>, fp: Int) {
        apps = loaded; fingerprint = fp; dirty = false
        // v219 (L1): every landed derivation is the
        // next cold start's seed.
        persistContext?.let {
            DerivedHomeStore.saveApps(it, loaded) } }
}

private enum class Screen { Home, HiddenApps }
enum class SearchMode { Device, Google }

@Composable
fun LauncherRoot(prefs: Prefs, widgetHost: AppWidgetHost) {
    val context = LocalContext.current
    // v219 (L2 + L1, home-reload trace §3): seed
    // SYNCHRONOUSLY — the warm process cache first
    // (SearchActivity already did this; LauncherRoot
    // seeded emptyList() and composed an app-less
    // home on EVERY recreation, warm or cold), then
    // the persisted derived-home snapshot, so a cold
    // process also opens with the last known list
    // and heals via the fingerprint check below.
    var apps by remember { mutableStateOf(
        AppCache.apps
            ?: DerivedHomeStore.loadSeedApps(context)
                .takeIf { it.isNotEmpty() }
            ?: emptyList()) }
    var screen by remember { mutableStateOf(Screen.Home) }
    // v219 (S-BATT): the ONE-TIME Doze-exemption
    // prompt. The decision is computed once per
    // composition birth from the persisted asked
    // flag + the live exemption state; dismissal
    // and decision both persist asked, so it can
    // never repeat. Never during the first-run
    // wizard. The same action lives permanently
    // in Settings > About & access > Battery
    // exemption.
    var batteryPromptOpen by remember {
        mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!prefs.setupWizardPending &&
            batteryPromptDecision(
                BatteryExemption.asked(context),
                BatteryExemption.isExempt(context))
                == BatteryPromptDecision.SHOW)
            batteryPromptOpen = true
    }
    if (batteryPromptOpen) {
        AlertDialog(
            onDismissRequest = {
                BatteryExemption.markAsked(context)
                batteryPromptOpen = false },
            containerColor = LocalDuoTheme.current.sheetSolid,
            title = { Text(tr("Let Boo(k) stay alive in the background?")) },
            text = { Text(tr("Android's battery saver can stop Boo(k) while you use other apps, so coming home can look like a reload. Exempting Boo(k) from battery optimisation helps it stay ready. This is Android's own switch — Boo(k) gains no other access, and you can change it any time in Settings › About & access › Battery exemption.")) },
            confirmButton = {
                Button(onClick = {
                    BatteryExemption.markAsked(context)
                    batteryPromptOpen = false
                    try { context.startActivity(
                        BatteryExemption.requestIntent(context)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (e: Throwable) { }
                }) { Text(tr("Exempt Boo(k)")) } },
            dismissButton = {
                TextButton(onClick = {
                    BatteryExemption.markAsked(context)
                    batteryPromptOpen = false
                }) { Text(tr("Not now")) } })
    }
    // v15: settings lives in SettingsActivity (own task, in Recents).
    fun openSettings(section: String? = null) {
        try {
            context.startActivity(Intent(context, SettingsActivity::class.java)
                .putExtra("settings_section", section ?: "root")
                .putExtra("settings_request_nonce", System.nanoTime())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP))
        } catch (e: Exception) { }
    }
    // v12: Boo(k) Search shortcut/activity (Good Lock One Hand
    // Operation+ etc.) asks for the device-search overlay.
    var searchMode by remember { mutableStateOf<SearchMode?>(null) }
    LaunchedEffect(searchMode) { if (searchMode != null) Haptics.searchOpen() }
    LaunchedEffect(SearchLaunchRequest.pending) {
        if (SearchLaunchRequest.pending) {
            SearchLaunchRequest.pending = false
            // v21: never open Boo(k) Search over the first-run wizard.
            if (!prefs.setupWizardPending) {
                screen = Screen.Home; searchMode = SearchMode.Device
            }
        }
    }
    LaunchedEffect(SettingsLaunchRequest.pendingSection) {
        SettingsLaunchRequest.pendingSection?.let { section ->
            SettingsLaunchRequest.pendingSection = null
            openSettings(section)
        }
    }
    // v55 (Barney): hidden apps' parent is the App Library.
    // Back/close from the vault lands back on the Library
    // (category preserved via LibraryUiState), and only the
    // next back from the Library goes home.
    fun returnFromHiddenApps() {
        prefs.updateLastLogicalPage(-1)
        LibraryReturnRequest.pending = true
        screen = Screen.Home
    }
    var menuApp by remember { mutableStateOf<AppEntry?>(null) }
    var dockPickerOpen by remember { mutableStateOf(false) }
    var tutorialOpen by remember { mutableStateOf(false) }
    // v14 home gesture audit (root surfaces): settings, interests,
    // system search, app menu, dock picker, island all close to home.
    LaunchedEffect(HomeResetRequest.counter) {
        if (HomeResetRequest.counter > 0) {
            screen = Screen.Home
            searchMode = null; menuApp = null; dockPickerOpen = false
            FolderUi.openId = null
            IslandState.minimise()
            SuggestionRefresh.tick++
        }
    }
    var currentUserPage by remember { mutableIntStateOf(prefs.lastLogicalPage.coerceAtLeast(0)) }
    var islandExpanded by remember { mutableStateOf(false) }
    // v22: page-edit state reported up — the capsule was covering
    // the editor's Done button (Barney's screenshot).
    var pageEditing by remember { mutableStateOf(false) }
    LaunchedEffect(HomeResetRequest.counter) {
        if (HomeResetRequest.counter > 0) islandExpanded = false
    }
    // v54: re-decode icons when the icon style / pack / Material
    // You palette changes (Prefs invalidates AppCache on change).
    // v62: reload when the inventory generation moves (package
    // install/remove/update) as well as on icon-style changes;
    // refreshAppsIfStale no-ops when nothing actually changed.
    LaunchedEffect(prefs.iconStyle, prefs.iconPackPackage,
        prefs.materialYouPalette, prefs.materialYouMode,
        prefs.iconScope, prefs.iconShape, AppCache.generation) {
        apps = withContext(Dispatchers.IO) {
            refreshAppsIfStale(context) }
        // v219 (L6): the first-populated witness —
        // how long the visible emptiness lasted on
        // this activity birth, once per birth.
        if (apps.isNotEmpty() &&
            !HomeCreateMark.firstAppsLogged) {
            HomeCreateMark.firstAppsLogged = true
            DiagLog.log(context,
                "home-first-apps n=" + apps.size +
                " afterMs=" +
                (System.currentTimeMillis() -
                    HomeCreateMark.startMs))
        }
    }
    // v62 belt and braces: cheap fingerprint check on home
    // press, in case a package callback was missed while the
    // process was dead. Event-driven only, no polling.
    LaunchedEffect(HomeResetRequest.counter) {
        if (HomeResetRequest.counter > 0)
            apps = withContext(Dispatchers.IO) {
                refreshAppsIfStale(context) }
    }
    // v7 back-gesture blink fix: back NEVER finishes/recreates the launcher.
    // Close the topmost thing (app menu -> search -> settings), otherwise
    // swallow it on home. Edit menu / Library category handle their own
    // back inside HomeScreen/AppLibraryPage (more specific handlers win).
    BackHandler {
        when {
            menuApp != null -> menuApp = null
            searchMode != null -> searchMode = null
            screen == Screen.HiddenApps -> returnFromHiddenApps()
            else -> { /* on home: do nothing, no refresh, no blink */ }
        }
    }
    // v14 hidden apps are filtered out of EVERYTHING visible: library,
    // search, suggested, dock (pinned + smart fill + recents), home
    // pages and pickers. Full list kept only for the hidden screen.
    val visibleApps = remember(apps, prefs.hiddenApps) {
        apps.filter { appKey(it) !in prefs.hiddenApps } }
    // v91 migration: legacy Automatic dock
    // (dockKeys == null, always re-picking) becomes
    // a fixed dock list with the same apps, once.
    LaunchedEffect(visibleApps, prefs.dockKeys) {
        if (prefs.dockKeys == null &&
            visibleApps.isNotEmpty())
            prefs.resetDock(visibleApps) }
    // v11 customisable dock: stored keys win; null = automatic defaults.
    val pinnedDock = remember(visibleApps, prefs.dockKeys, prefs.folders) {
        val keys = prefs.dockKeys
        if (keys == null) defaultDock(visibleApps)
        else keys.mapNotNull { k ->
            prefs.folderForKey(k)?.let { prefs.folderEntry(it) }
                ?: visibleApps.firstOrNull { appKey(it) == k } }
    }
    // v12 smart fill + v14 dock size: smart fill fills empty slots only
    // UP TO the chosen dock size (total favourites incl. fill, 1..5);
    // recents still follow after the divider. v14 perf: usage-stats
    // queries run on IO — they used to run synchronously in composition
    // on every resume, a real source of the launcher feeling sluggish.
    var dockTick by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                dockTick++; SuggestionRefresh.tick++ } }
        (context as? ComponentActivity)?.lifecycle?.addObserver(obs)
        onDispose { (context as? ComponentActivity)?.lifecycle?.removeObserver(obs) }
    }
    // v62: fingerprint check on every resume (installing from
    // Play then coming home must show the new app). Cheap
    // enumeration on IO, reload only on a real change.
    LaunchedEffect(dockTick) {
        if (dockTick > 0)
            apps = withContext(Dispatchers.IO) {
                refreshAppsIfStale(context) }
    }
    val shownPinnedDock = pinnedDock.take(prefs.dockSize)
    var smartFill by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    LaunchedEffect(visibleApps, shownPinnedDock, prefs.dockSmartFill, prefs.dockSize,
        dockTick, RecentApps.localPackages, SuggestionRefresh.tick,
        prefs.intentEngineEnabled, prefs.intentPausedUntil,
        prefs.intentSensitivity) {
        delay(250)
        smartFill = if (!prefs.dockSmartFill ||
            shownPinnedDock.size >= prefs.dockSize || visibleApps.isEmpty()) emptyList()
        else withContext(Dispatchers.IO) {
            // v93: over-fetch so dedupe can skip a
            // duplicate and take the next candidate.
            smartDockFill(context, visibleApps, shownPinnedDock,
                prefs.dockSize - shownPinnedDock.size + 8) }
    }
    // v14 opt-in: heavy app use -> interest topics (see Prefs). Runs on
    // IO with the same habit ranking as smart fill; only ever ADDS
    // removable, source-labelled interests.
    LaunchedEffect(dockTick) { prefs.consumeOutsideInbox() }
    // v29 learning sources (opt-in, on IO, source-labelled).
    // v61 battery: learning scans (installed apps,
    // calendar titles, geocoder) ran on EVERY resume.
    // Throttle to once per 6 hours, persisted.
    LaunchedEffect(apps, prefs.learnFromInstalled,
        prefs.learnFromCalendar, prefs.learnFromLocation, dockTick) {
        val learnSp = context.getSharedPreferences(
            "foldduo", Context.MODE_PRIVATE)
        val lastLearn = learnSp.getLong("lastLearnScanMs", 0L)
        if (apps.isNotEmpty() && (prefs.learnFromInstalled ||
                prefs.learnFromCalendar || prefs.learnFromLocation) &&
            System.currentTimeMillis() - lastLearn > 6 * 3600_000L) {
            learnSp.edit().putLong("lastLearnScanMs",
                System.currentTimeMillis()).apply()
            withContext(Dispatchers.IO) {
                learnFromInstalledApps(prefs, apps)
                learnFromCalendarTitles(context, prefs)
                learnFromCoarseLocation(context, prefs)
            }
        }
    }
    LaunchedEffect(apps, prefs.learnFromUsage, dockTick) {
        val usageSp = context.getSharedPreferences(
            "foldduo", Context.MODE_PRIVATE)
        val lastUsageLearn = usageSp.getLong("lastUsageLearnMs", 0L)
        if (prefs.learningConsented && prefs.learnFromUsage && apps.isNotEmpty() &&
            System.currentTimeMillis() - lastUsageLearn > 6 * 3600_000L) {
            usageSp.edit().putLong("lastUsageLearnMs",
                System.currentTimeMillis()).apply()
            val learned = withContext(Dispatchers.IO) {
                smartDockFill(context, visibleApps, emptyList(), 10).flatMap { app ->
                    topicsForApp(app.packageName, app.label, app.category)
                        .map { it to "${app.label} app usage" }
                }
            }
            learned.forEach { (topic, source) -> prefs.addOutsideInterest(topic, source) }
        }
    }
    val config = LocalConfiguration.current
    val widthDp = config.screenWidthDp
    // v16 split screen: in multi-window the WINDOW is the surface.
    // smallestScreenWidthDp still describes the display, so without
    // this the half-screen launcher would lay out as inner/book and
    // overflow. Compact window = single pages, no book spread, dock
    // at the bottom when the window is narrow (reachability), and
    // every metric below already fits the actual window size.
    val multiWindow = (context as? Activity)?.isInMultiWindowMode == true
    // smallest width identifies the inner display in either orientation
    // (screenWidthDp alone mistakes a landscape cover screen for inner).
    val inner = !multiWindow && config.smallestScreenWidthDp >= 600
    // v47 (Pixel 10 Pro Fold): book posture is the natural
    // display rotation (hinge vertical), not the
    // width/height ratio — the Pixel inner display is
    // slightly taller than wide naturally, so orientation
    // alone inverted book/single-page and side/bottom
    // dock versus the Z Fold. Z Fold unchanged: natural
    // was already landscape. See effectiveInnerLandscape.
    val displayRotation = try {
        (context as? Activity)?.display?.rotation ?: -1
    } catch (e: Exception) { -1 }
    val landscape = effectiveInnerLandscape(
        inner = inner,
        genuineFoldable = DeviceForm.isGenuineFoldable(context),
        multiWindow = multiWindow,
        rotation = displayRotation,
        configLandscape = if (multiWindow)
            config.screenWidthDp > config.screenHeightDp
            else config.orientation ==
                Configuration.ORIENTATION_LANDSCAPE)
    // v13 dock position: inner portrait is always bottom; elsewhere the
    // user's Left / Right / Bottom choice applies.
    val dockPosition = if (multiWindow &&
        config.screenWidthDp < 560) "bottom"
        else effectiveDockPosition(prefs.dockPosition,
            inner, landscape)
    val sideDock = dockPosition != "bottom"
    // v33: active layout system (canonical vs full-inner)
    // chosen before HomeScreen composes, so pins/widgets and
    // ensurePlaced only ever see the on-screen system's data.
    val layoutSystem = homeLayoutSystem(inner, landscape, prefs.bookMode,
        bottomDock = prefs.dockPosition == "bottom")
    // v191 (audit H4): activation is a SIDE EFFECT and no
    // longer runs during composition. activateLayout
    // mutates Compose state, writes SharedPrefs and can
    // grow userPageCount; running it mid-composition let
    // a fold/rotate flip activeLayout between a drop's
    // read and its savePinned()/saveWidgets() (keyed by
    // the CURRENT layout), writing placements into the
    // wrong layout store. Now it runs in an effect, and
    // while a drag/edit is in flight it WAITS for the
    // drop to land — so the drop's reads and saves all
    // happen under the layout the drag started in, and
    // the switch lands immediately after.
    LaunchedEffect(layoutSystem) {
        if (prefs.activeLayout != layoutSystem) {
            while (InteractionGuard.dragging ||
                InteractionGuard.widgetEditing) {
                kotlinx.coroutines.delay(50)
            }
            if (prefs.activeLayout != layoutSystem)
                prefs.activateLayout(layoutSystem)
        }
    }

    // ---- Default-home role handling (v3 fix) ----
    // Role requests MUST be launched for a result from an Activity, with no
    // FLAG_ACTIVITY_NEW_TASK. v2 added NEW_TASK + plain startActivity, which
    // makes the system cancel the request silently — that is why the button
    // appeared to do nothing.
    var homeRefresh by remember { mutableIntStateOf(0) }
    var homeStatusMessage by remember { mutableStateOf<String?>(null) }
    val isDefaultHome = remember(homeRefresh, screen) { isHomeRoleHeld(context) }
    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        homeRefresh++
        homeStatusMessage = tr(when {
            isHomeRoleHeld(context) -> "Boo(k) is now your default home app."
            result.resultCode == android.app.Activity.RESULT_OK ->
                "Request accepted, but Android does not report Boo(k) as default yet — check Settings → Apps → Default apps → Home app."
            else -> "Not set as default. You can also set it in Settings → Apps → Default apps → Home app → Boo(k)."
        })
    }
    // Re-check whenever we come back to the foreground (e.g. after system Settings).
    val activity = context as? ComponentActivity
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) homeRefresh++
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }
    fun requestHomeRole() {
        if (Build.VERSION.SDK_INT >= 29) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                try {
                    // No NEW_TASK flag: launched for result from this Activity.
                    roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    return
                } catch (e: Exception) {
                    homeStatusMessage = tr("Role request failed") + " (${e.javaClass.simpleName}); " + tr("opening home settings instead.")
                }
            }
        }
        openHomeSettings(context)
    }

    // Recents for the dock: usage-stats if granted, else locally tracked launches.
    // Recomputed when apps load, when a launch is recorded, and on resume.
    var recents by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    // v93: dockTick = every home resume, so recents
    // refresh after using another app; localPackages
    // covers launches from Boo(k) itself.
    LaunchedEffect(visibleApps, shownPinnedDock,
        RecentApps.localPackages, homeRefresh, dockTick,
        prefs.dockRecents) {
        // v71: recents off = pinned/smart-fill only, and
        // no usage-stats query is run for them at all.
        recents = if (!prefs.dockRecents || visibleApps.isEmpty())
            emptyList()
            else withContext(Dispatchers.IO) {
                // v93: over-fetch, dedupe skips to next.
                dockRecents(context, visibleApps,
                    shownPinnedDock, max = 10,
                    force = dockTick > 0) }
    }
    // v93 (Barney): no dock duplicates for any
    // reason — pinned > suggested > recents, folder
    // members and pinned-but-unshown apps blocked
    // too, stale async lists guarded at display.
    val dockDeduped = dedupeDockApps(
        pinned = shownPinnedDock, suggested = smartFill,
        recents = recents,
        suggestedSlots = (prefs.dockSize -
            shownPinnedDock.size).coerceAtLeast(0),
        recentSlots = 2,
        pinnedMemberKeys = pinnedDock.flatMap { app ->
            if (app.packageName == "folder")
                prefs.folderById(app.className)?.keys
                    ?: emptyList()
            else listOf(appKey(app)) }.toSet())
    val dock = dockDeduped.pinned + dockDeduped.suggested
    val dockRecentsShown = dockDeduped.recents

    LaunchedEffect(prefs.islandOverlay, prefs.islandOn, homeRefresh) {
        if (prefs.islandOverlay && prefs.islandOn) IslandOverlayService.start(context)
        else IslandOverlayService.stop(context)
    }
    LaunchedEffect(prefs.taskbarEnabled, homeRefresh) {
        if (prefs.taskbarEnabled) TaskbarOverlayService.start(context)
        else TaskbarOverlayService.stop(context)
    }
    val rootTheme = LocalDuoTheme.current
    // v15: one remembered brush — no per-recomposition gradient rebuild,
    // and no blur layer over the wallpaper at all (system wallpaper +
    // a single scrim gradient is the whole background cost).
    val rootBrush = remember(rootTheme, prefs.useWallpaper, screen) {
        if (prefs.useWallpaper && screen == Screen.Home)
            Brush.verticalGradient(listOf(
                rootTheme.scrimTop, rootTheme.scrimMid, rootTheme.scrimBottom))
        else Brush.verticalGradient(
            listOf(rootTheme.gradientTop, rootTheme.gradientBottom)) }
    val rootBg = Modifier.background(rootBrush)
    // v15.1 FREEZE FIX: the drag tracker is a pointerInput on this ROOT
    // container (an ancestor of everything, Initial pass). v15 put it in
    // a full-screen Box sibling with zIndex 59 — that Box was the topmost
    // hit target for EVERY touch, so home rendered but nothing underneath
    // ever received input. As an ancestor it observes first and consumes
    // only while a drag session is actually active.
    Box(Modifier.fillMaxSize().then(rootBg).then(Modifier.dragTrackerInput())) {
        when (screen) {
            Screen.Home -> HomeScreen(HomeScreenArgs(
                prefs = prefs, apps = visibleApps, dock = dock,
                recents = dockRecentsShown, inner = inner, landscape = landscape,
                sideDock = sideDock, dockPosition = dockPosition,
                pinnedDock = shownPinnedDock,
                suggestedDockKeys = dockDeduped.suggested
                    .map { appKey(it) }.toSet(),
                widgetHost = widgetHost,
                onSearch = { searchMode = SearchMode.Device },
                onGoogleSearch = { searchMode = SearchMode.Google },
                onLongPressApp = { menuApp = it },
                onUserPageChanged = { currentUserPage = it },
                onCustomiseDock = { dockPickerOpen = true },
                onPageEditChanged = { pageEditing = it },
                searchOverlayOpen = searchMode != null,
                onHiddenApps = { screen = Screen.HiddenApps },
                onNewsSettings = { openSettings("discover/left") },
                onSettings = { section -> openSettings(section) }))
            Screen.HiddenApps -> HiddenAppsScreen(prefs, apps,
                onBack = { returnFromHiddenApps() })
        }
        // v12: island follows the DOCK side (dock left -> island top-left,
        // dock right -> top-right) so the screen never has furniture on
        // both sides. Bottom-dock (inner portrait) keeps top-right.
        if (prefs.islandOn && screen == Screen.Home && !pageEditing) {
            val islandLeft = sideDock && dockPosition == "left"
            // v22: CENTRE-aligned with the dock/search column.
            // v21 aligned the capsule's edge with the search
            // pill's edge, but the capsule is wider than the pill,
            // so its centre sat ~4dp off the dock centre and it
            // looked off (Barney). The capsule now lives in a
            // rail-width box (92dp side dock; bottom dock =
            // twice the measured search-button gap centre
            // from the right edge, nominal 120dp, v41) and
            // centres itself in it when minimised, so with
            // the bottom dock in any orientation the capsule
            // is horizontally centred on that gap; expanded
            // it anchors to the search pill edge.
            // v24: FULL-WIDTH capsule container. The old 92dp
            // rail box meant the expanded card overflowed its
            // parent — most of the card sat outside the hit-test
            // bounds, so taps on it never reached the detector
            // (only the sliver over the rail worked). That, plus
            // silent BAL blocking, is why expanded taps kept
            // "not opening the app". SideIsland now positions
            // minimised/expanded itself inside the full width.
            // v40 (Barney: capsule went ever so slightly too
            // high — centre it between the top of the dock and
            // the bottom of the status bar). Measured dock
            // top when it matches this surface, deterministic
            // full-dock geometry otherwise; the overlay uses
            // the same maths, so crossing to an app does not
            // move it. Bottom dock keeps the 8dp anchor.
            val capsuleDensity = LocalDensity.current
            val statusBarDp = with(capsuleDensity) {
                WindowInsets.statusBars.getTop(this).toDp().value }
            val measuredDockTop = DockFrame.topDp?.takeIf {
                DockFrame.screenWidthDp == config.screenWidthDp &&
                    DockFrame.screenHeightDp == config.screenHeightDp }
            // v43: bottom dock = exact right-dock location.
            val capsuleTopDp = capsuleTopOffsetDp(
                dockTopBelowStatusDp = measuredDockTop
                    ?.minus(statusBarDp),
                contentHeightDp = config.screenHeightDp - statusBarDp)
            // v41: LauncherCapsule pancakes on the App
            // Library (covers the Sort button otherwise).
            Box(Modifier.align(if (islandLeft) Alignment.TopStart
                               else Alignment.TopEnd)
                    .zIndex(30f).fillMaxWidth()) {
                LauncherCapsule(prefs, islandLeft = islandLeft,
                    capsuleTopDp = capsuleTopDp,
                    onExpandedChange = { islandExpanded = it })
            }
        }
        else if (islandExpanded) islandExpanded = false
        // v5: search is an overlay sheet over home, not a whole page.
        AnimatedVisibility(visible = searchMode != null && screen == Screen.Home,
            enter = fadeIn(tween(180)), exit = fadeOut(tween(150))) {
            SearchOverlay(visibleApps, recents, dock, searchMode ?: SearchMode.Device,
                originDockPosition = dockPosition, originSideDock = sideDock,
                onModeChange = { searchMode = it }, onDismiss = { searchMode = null },
                onLongPressApp = { menuApp = it })
        }
        menuApp?.let { app ->
            if (app.packageName == "folder") {
                // Long-press on a folder opens it (rename/dissolve inside).
                LaunchedEffect(app.className) {
                    FolderUi.openId = app.className; menuApp = null }
            } else AppMenu(app, prefs, currentUserPage, shownPinnedDock, visibleApps) { menuApp = null }
        }
        FolderOverlay(prefs, visibleApps, currentUserPage,
            sideDock = sideDock, dockRight = dockPosition != "left",
            inner = inner) { menuApp = it }
        // v15 root-level drag session: ghost lives at the root so a drag
        // survives its source surface unmounting (Library -> home page
        // turn was cancelling the icon's own detector and the icon
        // vanished mid-drag). The tracker is on the root container
        // (dragTrackerInput) — NEVER a full-screen overlay Box, which
        // would swallow every touch (v15 freeze). See IconDragGhost.
        DragGhostOverlay(prefs, visibleApps)
        WidgetDragGhostOverlay()
        if (dockPickerOpen) DockPickerDialog(prefs, visibleApps, dock,
            onAllDockSettings = {
                dockPickerOpen = false
                openSettings("home/dock") }) {
            dockPickerOpen = false }
        AppLockOverlay(prefs)
        // v16 first-start setup wizard: fresh installs only (Prefs
        // marks existing users done; they can re-run it from
        // Settings -> About & access).
        if (prefs.setupWizardPending) Box(Modifier.fillMaxSize().zIndex(80f)) {
            SetupWizard(prefs, isDefaultHome, homeStatusMessage,
                onRequestHomeRole = { requestHomeRole() },
                onFinish = { /* prefs flag cleared in wizard */ },
                onOpenTutorial = { tutorialOpen = true })
        }
        if (tutorialOpen) Box(Modifier.fillMaxSize().zIndex(81f)) {
            TutorialScreen { tutorialOpen = false }
        }
    }
}

@Composable
private fun themeAccentForCapsule(): Color = LocalDuoTheme.current.accent

private fun formatMediaTime(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val h = totalSec / 3600; val m = (totalSec % 3600) / 60
    val sec = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec)
        else "%d:%02d".format(m, sec)
}

/** v26 capsule media transport button (drawn glyphs, no emoji). */
@Composable
fun MediaCapsuleButton(kind: String, big: Boolean = false,
                       brandColour: Int = 0,
                       onClick: () -> Unit) {
    val theme = LocalDuoTheme.current
    val size = if (big) 52.dp else 42.dp
    // v76: coloured button mimics the app colour
    // (YouTube red); grey prev/next stay grey.
    val bigColour = if (brandColour != 0)
        Color(brandColour) else theme.accent
    Surface(shape = CircleShape,
        color = if (big) bigColour else theme.onIsland.copy(alpha = .14f),
        modifier = Modifier.size(size).clickable { onClick() }
            .a11yMergedButton(tr(when (kind) {
                "prev" -> "Previous track"
                "next" -> "Next track"
                "pause" -> "Pause"
                else -> "Play" })) { onClick() }) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(if (big) 24.dp else 20.dp)) {
                val u = this.size.width / 24f
                val c = if (big) {
                    if (bigColour.luminance() > 0.6f)
                        Color.Black else Color.White
                } else theme.onIsland
                fun tri(x: Float, flip: Boolean) {
                    val path = androidx.compose.ui.graphics.Path().apply {
                        if (!flip) { moveTo(x * u, 5f * u)
                            lineTo((x + 11f) * u, 12f * u)
                            lineTo(x * u, 19f * u) }
                        else { moveTo((x + 11f) * u, 5f * u)
                            lineTo(x * u, 12f * u)
                            lineTo((x + 11f) * u, 19f * u) }
                        close()
                    }
                    drawPath(path, c)
                }
                when (kind) {
                    // v75: shared drawn geometry, centred
                    // on the 24-box midline (y 5..19).
                    "play" -> {
                        val pts = mediaPlayTriangle24()
                        val path = androidx.compose.ui.graphics
                            .Path().apply {
                            moveTo(pts[0].first * u,
                                pts[0].second * u)
                            lineTo(pts[1].first * u,
                                pts[1].second * u)
                            lineTo(pts[2].first * u,
                                pts[2].second * u)
                            close() }
                        drawPath(path, c)
                    }
                    "pause" -> mediaPauseBars24().forEach { b ->
                        drawRect(c,
                            androidx.compose.ui.geometry.Offset(
                                b[0] * u, b[1] * u),
                            androidx.compose.ui.geometry.Size(
                                b[2] * u, b[3] * u))
                    }
                    "prev" -> { drawRect(c,
                        androidx.compose.ui.geometry.Offset(4f * u, 5f * u),
                        androidx.compose.ui.geometry.Size(3f * u, 14f * u))
                        tri(9f, true) }
                    "next" -> { tri(4f, false); drawRect(c,
                        androidx.compose.ui.geometry.Offset(17f * u, 5f * u),
                        androidx.compose.ui.geometry.Size(3f * u, 14f * u)) }
                }
            }
        }
    }
}

/** v41 (Barney): in-launcher capsule, pancaking on the
 *  App Library so it does not cover the Sort button.
 *  Same edge pancake + same one-tween squash/spring as
 *  the overlay (no springs — the v40 vibration). Tap the
 *  pancake to summon the full minimised capsule; expanded
 *  and ongoing calls stay full; leaving the Library (or
 *  expanding, then minimising) resets the summon, so the
 *  Library always starts uncovered. */
@Composable
fun LauncherCapsule(prefs: Prefs, islandLeft: Boolean,
                    capsuleTopDp: Float,
                    onExpandedChange: (Boolean) -> Unit) {
    var summoned by remember { mutableStateOf(false) }
    val library = IslandState.libraryForeground.value ||
        IslandState.searchForeground.value
    val events = IslandState.events.value
    // v148: probe the For now pick even with zero
    // notifications, so the capsule can show
    // minimised for a relevant suggestion alone.
    CapsuleIntentProbe(prefs, events)
    val capsuleShown = capsuleIntentOnlyShown(
        events.isNotEmpty(), CapsuleIntentState.shown,
        prefs.intentEngineEnabled &&
            prefs.intentCapsuleEnabled)
    val expanded = IslandState.mode.value ==
        CapsuleMode.Expanded && capsuleShown
    // v46 (Barney): after opening the capsule on the
    // Library it retracts back to the pancake after 3s —
    // summoned from the pancake, or minimised after being
    // expanded there. Expanded/ringing call stay full;
    // leaving the Library resets as before.
    var wasExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(library, expanded) {
        if (!library) { summoned = false; wasExpanded = false }
        else if (expanded) { summoned = false; wasExpanded = true }
        else if (wasExpanded) { wasExpanded = false; summoned = true }
    }
    LaunchedEffect(summoned, library, expanded) {
        if (summoned && !expanded) {
            // v146: full dwell after the morph
            // lands, same as the overlay deadline.
            delay(OVERLAY_SHOW_MS +
                CAPSULE_MORPH_TWEEN_MS)
            summoned = false
        }
    }
    // v58/v105: live activities pancake on Library/
    // search after their 3s window; ringing stays
    // full, and home proper never auto-pancakes.
    val liveUntil = IslandState.launcherLiveShowUntilMs.value
    var liveNow by remember { mutableLongStateOf(
        System.currentTimeMillis()) }
    LaunchedEffect(liveUntil, expanded, summoned) {
        liveNow = System.currentTimeMillis()
        val wait = liveUntil - liveNow
        if (wait > 0) {
            delay(wait)
            liveNow = System.currentTimeMillis()
        }
    }
    val hasLive = events.any { isLiveActivity(it.ongoing,
        it.isCall, it.isMedia) }
    // v104/v105: only a RINGING call stays full
    // (capsuleCallActive resolves ringing against
    // IslandState); an ongoing call pancakes after
    // its 3s window over apps/Library/search, but
    // on home proper the bubble simply stays.
    val callActive = events.any { capsuleCallActive(it.isCall) }
    // v169: ONE gate — home proper overrides every
    // pancake input (stale Library/search flag, live
    // deadline, user swipe state from over an app).
    val pancaked = capsuleHomePancakedAll(
        homeProper = capsuleOnHomeProper(true,
            IslandState.libraryForeground.value,
            IslandState.searchForeground.value),
        userPancaked = IslandState.userPancaked.value,
        libraryOrSearch = library,
        hasEvents = capsuleShown, hasLive = hasLive,
        expanded = expanded, callActive = callActive,
        summoned = summoned, nowMs = liveNow,
        liveShowUntilMs = liveUntil,
        homeSwipePancaked =
            IslandState.homeSwipePancaked.value)
    // v69: minimised container wide enough for the
    // bubble it centres (2 icons + call timer was
    // clipped to "0" by the 92dp rail).
    // v141: one canonical order (Island.kt).
    val orderedMini = capsuleCanonicalOrder(events,
        IslandState.selectedKey.value,
        IslandState.lastLiveKey.value,
        IslandState.lastNormalKey.value)
    val miniAppCounts = miniCapsuleApps(
        orderedMini.map { it.pkg })
    val shownMini = miniAppCounts.take(2).map { (pkg, _) ->
        orderedMini.first { it.pkg == pkg } }
    // v105: count everything the bubble renders —
    // exact badge counts, the live timer text (hour
    // included), fontScale — capped at this surface
    // (miniCapsuleLayout drops overflow, then badges,
    // before anything wraps), exactly as the overlay
    // window does. SideIsland recomputes the same
    // plan for its rail + show flags, so the outer
    // container can never squeeze the bubble.
    val miniContainerDp = if (events.isEmpty())
        CAPSULE_INTENT_MINI_WIDTH_DP
    else miniCapsuleContainerForApps(
        orderedMini.map { it.pkg },
        shownMini.any { it.isCall },
        shownMini.any { it.isMedia },
        badgeCounts = miniShownBadgeCounts(
            shownMini, miniAppCounts),
        timerText = shownMini.firstOrNull { it.isCall }
            ?.let { capsuleMiniTimerText(
                it.callElapsedMs()) },
        fontScale = LocalDensity.current.fontScale,
        screenWidthDp =
            LocalConfiguration.current.screenWidthDp)
    // v45 (Barney video: capsule sat over Sort, then
    // pancaked with no visible animation; double
    // animation clearly): the v43 coalescing delay held
    // the FULL capsule over the Library/Sort for up to
    // 350ms and state flips could replay the squash.
    // Now the target drives ONE shared progress
    // animation immediately (CapsulePancakeTransition,
    // also used by the overlay): squash starts the
    // moment the Library is targeted, Sort is uncovered
    // as it arrives, and a mid-flight flip retargets
    // the same Animatable — never a second play.
    // v70: no events, no capsule layer at all — a stale
    // pancake can never linger as an untappable icon.
    // v135 exception: the undo pill after a pancake
    // dismiss of the last event.
    if (!capsuleShown) {
        if (IslandState.undoDismissActive(
                System.currentTimeMillis()))
            Box(Modifier.fillMaxWidth().statusBarsPadding()
                .padding(top = capsuleTopDp.dp),
                contentAlignment = if (islandLeft)
                    Alignment.TopStart else Alignment.TopEnd) {
                Box(Modifier.padding(horizontal = 8.dp)) {
                    PancakeUndoPill() } }
        return
    }
    // v148: ONE shared CapsuleRoot — home and
    // overlay compose this exact root (Barney:
    // carbon-copy the launcher capsule). Home
    // host modifier is only the status-bar inset;
    // the overlay host compensates its window
    // width so this root's internal geometry is
    // identical there (Island.kt geometry proof).
    val capsuleContext = LocalContext.current
    // v205 Step 0: home composes the named surface
    // (CapsuleSurface) — the same wrapper the
    // overlay host composes. Home's contract
    // outputs are the no-ops they always were:
    // its window never shrinks, so no settle is
    // consumed, no landing frame is awaited and
    // no geometry applier listens for touches.
    CapsuleSurface(prefs,
        islandLeft = islandLeft,
        expanded = expanded,
        pancaked = pancaked,
        miniWidthDp = miniContainerDp,
        topPaddingDp = capsuleTopDp,
        animateAppear = capsuleAppearAnimated(
            homeSurface = true,
            pancaked = pancaked,
            overlayAppear = false,
            suppressAppear = false),
        homeSurface = true,
        onDriverSettled = { },
        onLandingFrame = { },
        onTouchStreamActive = { },
        // v199 C: the stack's screen top = the
        // status-bar inset the root modifier adds
        // + capsuleTopDp (which is measured below
        // the status bar — see its computation in
        // HomeScreen).
        stackTopDp = with(LocalDensity.current) {
            WindowInsets.statusBars.getTop(this)
                .toDp().value } + capsuleTopDp,
        onSummon = {
            IslandState.userPancaked.value = false
            IslandState.homeSwipePancaked.value =
                false
            summoned = true
            IslandState.noteLiveInteraction()
            Haptics.islandExpand() },
        onExpandedChange = onExpandedChange,
        rootModifier = Modifier.statusBarsPadding(),
        capsuleWrapperModifier =
            Modifier.onGloballyPositioned { coords ->
            // v103: record the exact card top in
            // physical px against the physical
            // window-metrics bounds — the overlay
            // anchors to this px directly (see
            // capsuleAnchorTopPx). positionInRoot is
            // physical with edge-to-edge decor.
            val bounds = try {
                (capsuleContext.getSystemService(
                    android.view.WindowManager::class.java))
                    ?.currentWindowMetrics?.bounds
            } catch (e: Exception) { null }
            if (bounds != null)
                prefs.recordCapsuleAnchorPx(
                    coords.positionInRoot().y.toInt(),
                    bounds.width(), bounds.height()) })
}

/** v148: THE capsule root, carbon-copied.
 *  Home (LauncherCapsule) and the overlay
 *  service compose THIS root — same dimensions
 *  (fillMaxSize expanded / fillMaxWidth else,
 *  of the full surface), same TopStart/TopEnd
 *  alignment, same top padding slot, same
 *  catcher -> capsule -> undo order, same
 *  CapsulePancakeTransition wrapping the same
 *  SideIsland with the same width cap. The
 *  only host differences are the modifiers /
 *  callbacks passed in: home adds the status-
 *  bar inset + anchor recording; the overlay
 *  adds requiredWidth(surface) + compensating
 *  offset so this root measures full-surface
 *  inside any window width (the window then
 *  only clips invisible inward area, exactly
 *  like the home activity edge). No overlay-
 *  only container, alignment or driver exists
 *  to drift. */
@Composable
fun CapsuleRoot(prefs: Prefs,
                islandLeft: Boolean,
                expanded: Boolean,
                pancaked: Boolean,
                miniWidthDp: Float,
                topPaddingDp: Float,
                animateAppear: Boolean,
                homeSurface: Boolean,
                onSummon: () -> Unit,
                onExpandedChange: (Boolean) -> Unit = {},
                onSquashStart: () -> Unit = {},
                onSettled: () -> Unit = {},
                onMorphRunningChange: (Boolean) -> Unit = {},
                // v203 (divergence audit Q1): the
                // minimised branch of the morph
                // reported a layout inside this
                // root — the overlay host turns it
                // into the presented-frame signal
                // its sheet shrink waits for. Home
                // leaves it a no-op (its window
                // never shrinks).
                onMinimisedBranchLaidOut: () -> Unit = {},
                // v212: the minimised branch's
                // witness report (its layout rect
                // + the surface's presentation
                // state), forwarded to SideIsland.
                // Optional — only the overlay host
                // passes it; home passes nothing
                // and the branch's modifier chain
                // is then exactly the pre-v212 one.
                onMinimisedBranchWitness:
                    ((CapsuleBranchWitness) -> Unit)? =
                        null,
                surfaceWidthDp: Int? = null,
                surfaceHeightDp: Int? = null,
                // v199 C: the stack's real top on the
                // physical screen (dp). The expanded
                // column's height cap is computed
                // from THIS, not the old fixed 72dp
                // guess: with a recorded anchor above
                // 72dp the guess let the stack's
                // bottom run past the screen edge by
                // the difference. Null = legacy guess.
                stackTopDp: Float? = null,
                // v209 (S1): the host's published
                // mini plan (overlay only — see
                // CapsuleSurface). Forwarded to
                // SideIsland; home passes nothing.
                hostMiniPlan: CapsuleMiniPlan? = null,
                rootModifier: Modifier = Modifier,
                capsuleWrapperModifier: Modifier = Modifier) {
    // v203 (divergence audit Q3): the stack
    // cap is fed the HOST pair on both
    // surfaces again — the display in use and
    // the stack's real top on it (home: the
    // activity's configuration via SideIsland's
    // null handling; overlay: the service's
    // physicalSurfaceDp + recorded anchor,
    // the v200 inputs). v202's Item G measured
    // pair is DELETED: it fed the cap the
    // latched WINDOW's height, and the latch
    // can exceed the display in use, so the
    // cap inflated past the visible bottom,
    // the column counted as fitting, its
    // scroll never enabled and the bottom
    // cards (the For now cards, by stack
    // order) sat off-screen unscrolled —
    // Barney's 17:20 screenshot. The column,
    // the cap formula and the scroll rule
    // were always shared; the inputs were
    // the divergence.
    Box(rootModifier.then(
            if (expanded) Modifier.fillMaxSize()
            else Modifier.fillMaxWidth())
            .padding(top = topPaddingDp.dp),
        contentAlignment = if (islandLeft)
            Alignment.TopStart else Alignment.TopEnd) {
        // v83: tap outside the extended capsule
        // retracts to minimised. Catcher only
        // while expanded (reply typing exempt);
        // the capsule is composed after/on top.
        if (expanded && !IslandState.replyEditing.value)
            // v165: true tap only — scroll/drag
            // intention never retracts.
            Box(Modifier.fillMaxSize().a11yClear()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        IslandState.tapOutsideExpanded() })
                })
        Box(capsuleWrapperModifier) {
            CapsulePancakeTransition(
                pancaked = pancaked,
                islandLeft = islandLeft,
                expanded = expanded,
                miniWidthDp = miniWidthDp,
                onSummon = onSummon,
                onSquashStart = onSquashStart,
                onSettled = onSettled)
                    { showExpanded, onMorphRunning ->
                SideIsland(prefs, islandLeft = islandLeft,
                    homeSurface = homeSurface,
                    onExpandedChange = onExpandedChange,
                    visualExpanded = showExpanded,
                    onMorphRunningChange = { running ->
                        onMorphRunning(running)
                        onMorphRunningChange(running) },
                    onMinimisedBranchLaidOut =
                        onMinimisedBranchLaidOut,
                    onMinimisedBranchWitness =
                        onMinimisedBranchWitness,
                    // v128: max stays the expanded
                    // container even while retracting
                    // — dropping it to the mini width
                    // the instant expanded flipped
                    // crushed the morph into the mini
                    // box on frame one (card vanished,
                    // pill popped). The mini bubble is
                    // anchored top dock-side, so the
                    // wider cap does not move it.
                    modifier = Modifier.widthIn(max =
                        CAPSULE_EXPANDED_CONTAINER_WIDTH_DP.dp),
                    animateAppear = animateAppear,
                    surfaceWidthDp = surfaceWidthDp,
                    // v203: the host pair, straight
                    // through on both surfaces (the
                    // v202 measured-pair substitution
                    // is deleted — see the note at
                    // this root's head).
                    surfaceHeightDp = surfaceHeightDp,
                    hostMiniPlan = hostMiniPlan,
                    stackTopDp = stackTopDp)
            }
        }
        // v135 undo pill below the bubble.
        Box(Modifier.align(if (islandLeft)
                Alignment.TopStart else Alignment.TopEnd)
            .padding(top = 56.dp, start = 8.dp, end = 8.dp)) {
            PancakeUndoPill() }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SideIsland(prefs: Prefs, islandLeft: Boolean = false, onExpandedChange: (Boolean) -> Unit = {}, modifier: Modifier = Modifier, animateAppear: Boolean = true, visualExpanded: Boolean? = null, onMorphRunningChange: (Boolean) -> Unit = {},
    // v203 (divergence audit Q1): fired from
    // the morph's minimised branch when it
    // reports a layout — the overlay host's
    // sheet shrink waits for a presented
    // frame of exactly this branch. Default
    // no-op; home never shrinks a window.
    onMinimisedBranchLaidOut: () -> Unit = {},
    // v212: the minimised branch's witness
    // report — the branch's layout rect (in
    // window coordinates) plus this
    // composition's presentation state,
    // built at the branch's own layout and
    // consumed ONLY by the overlay host (the
    // content witness line + the C2
    // presented signal). Default null; the
    // branch carries the extra layout
    // observer ONLY when a host passes it,
    // so home's modifier chain is untouched.
    onMinimisedBranchWitness:
        ((CapsuleBranchWitness) -> Unit)? = null,
    // v145: THE one capsule composable, hosted
    // identically on home and in the overlay
    // window (Barney: copy the launcher animation).
    // homeSurface only arms the return-to-launcher
    // summonScale below; every other driver —
    // appear, morph transition, content — is the
    // same code on both surfaces. Fixed per call
    // site, never flips for an instance.
    homeSurface: Boolean = true,
    // v147: surface dims override. Home leaves
    // these null (activity configuration, the
    // proven reading); the overlay passes its
    // actual window-metrics surface, because a
    // service configuration need not agree with
    // the activity's and sized the expanded
    // card / mini cap differently from home.
    surfaceWidthDp: Int? = null,
    surfaceHeightDp: Int? = null,
    // v199 C: the expanded stack's real screen
    // top (dp) from the host root — the height
    // cap's input (see CapsuleRoot). Null keeps
    // the legacy 72dp guess for any other host.
    stackTopDp: Float? = null,
    // v209 (S1, capsule-expand-jump trace §6):
    // the host's published mini plan. The
    // overlay passes it (its host derives the
    // mini layout ONCE per beat and publishes
    // it — IslandOverlay.publishMiniPlan);
    // home passes nothing and the minimised
    // branch below keeps its in-composition
    // derivation byte-for-byte. When present,
    // the branch consumes the plan — container
    // width, overflow/badge drop decisions and
    // the bubble width the wide test judges —
    // instead of re-deriving them from live
    // state at composition time: pre-v209 that
    // third derivation could disagree with
    // the host latch's by one badge width
    // (10.56dp) when a shown app's count
    // crossed 1<->2 between the two readings,
    // and the morph started from the wrong
    // width — the expansion jump. The branch
    // still derives WHAT it renders (shown
    // events, counts) live; only the width
    // maths is the plan's.
    // v210 (S1/S2, capsule-v209-jump trace
    // Q0/Q0c): WHAT renders is the plan's now
    // too. v209's live content derivation let
    // the tap's own selection writes re-render
    // the at-rest pill a beat BEFORE the host
    // beat could start the morph — the filmed
    // tap-time step. The branch below consumes
    // the plan's shown keys + counts (resolved
    // against the live events, so icons and
    // the call timer stay current objects),
    // through the outgoing latch (S2): the
    // plan is frozen at morph start for the
    // flight, so a mid-flight republication
    // cannot re-render or re-measure the
    // outgoing branch. Home passes no plan:
    // none of this engages, and home's path
    // is byte-identical in effect.
    hostMiniPlan: CapsuleMiniPlan? = null) {
    // v28 CLEAN-SHEET capsule UI. All state lives in IslandState
    // (one state machine shared by launcher + overlay); this is a
    // pure rendering of it. Composing/disposing — app switch,
    // fold, overlay show/hide — changes nothing, so it cannot
    // pop or extend unasked. Plain tap handling:
    // combinedClickable for tap/long-press (media buttons are
    // clickable children and win their own taps), one
    // detectDragGestures for swipes (fires once past 48dp).
    val context = LocalContext.current
    val animatorScale = rememberAnimatorDurationScale()
    val events = IslandState.events.value
    val mode = IslandState.mode.value
    val capsuleShown = capsuleIntentOnlyShown(
        events.isNotEmpty(), CapsuleIntentState.shown,
        prefs.intentEngineEnabled &&
            prefs.intentCapsuleEnabled)
    val modeExpanded = mode == CapsuleMode.Expanded &&
        capsuleShown
    // v143: visualExpanded freezes the expanded
    // content through a direct expanded->pancake
    // squash (mode already minimised) and holds
    // an expand until an unsquash settles, so the
    // inner morph and the pancake squash never
    // run at the same time. Null = follow mode.
    val expanded = (visualExpanded ?: modeExpanded) &&
        capsuleShown
    val event = IslandState.selectedEvent()
    // v105: effective dock position for the expanded
    // bubbles' dock-rail clearance (geometry in
    // Island.kt), resolved the same way home/overlay
    // resolve the capsule side and reconciled with
    // islandLeft, so the card clears the rail on a
    // side dock and keeps the settled inset/reserve
    // on the bottom dock, identical on both surfaces.
    val capsuleConfig = LocalConfiguration.current
    val dockPosition = if (islandLeft) "left"
        else effectiveDockPosition(context,
            prefs.dockPosition)
            .let { if (it == "left") "bottom" else it }

    // Overlay window sizing hook (expand = size once, minimise =
    // shrink after animation). Idempotent; no state change here.
    LaunchedEffect(modeExpanded) {
        onExpandedChange(modeExpanded) }
    // v143: report the one inner morph's running
    // edges so the pancake squash can sequence
    // after it and the overlay window can shrink
    // in the morph-end beat, not on a later timer.
    // v145: same transition object on home and
    // overlay; its isRunning edges sequence the
    // pancake squash and the overlay window shrink.
    // v199 B (Barney 25 Dec 11:43, home video:
    // the expanded cards retract by VANISHING in
    // one frame — "Cards retracts will need a
    // smooth animation pretty please not just
    // disappear"): HOME retract gets the pancake
    // technique, the same one v190 rebuilt the
    // overlay on. EXPAND IS UNTOUCHED: the morph
    // below still runs it byte-for-byte. Only the
    // expanded -> minimised direction is
    // intercepted: the morph target is HELD at
    // expanded while one Animatable scales the
    // natural-size expanded content down into
    // the pill's measured bounds
    // (capsuleOverlayTransformScale — the v190
    // arithmetic verbatim; origin on the
    // dock-edge top corner, so the anchor corner
    // never moves and no translation exists). At
    // landing the target flips with an instant
    // spec and the layer snaps to identity in
    // the same frame: the pill is composed once,
    // at exactly the bounds the scaled stack
    // ended in — no cut, no gap, no slide.
    // Sizes are recorded passively from the
    // morph's own content branches and read
    // ONLY inside the layer lambda — nothing
    // sizes a layout or window from them (the
    // v189 loop cannot recur). A composition
    // born expanded (sizes unknown) falls back
    // to the legacy morph for that one retract.
    // v202 (differential audit, 25 Dec): the
    // intercept above was HOME-ONLY — every one
    // of its gates was inert on the overlay, so
    // the overlay retract ran the raw morph
    // (frame-proven hold -> cut) while home ran
    // the transform; v200's "same code path"
    // held only for expand, and the verdict
    // survived three architectures. The
    // intercept now lives in ONE shared driver
    // (CapsuleRetractIntercept, IslandOverlay
    // .kt) driven identically here on both
    // surfaces — no homeSurface branch remains
    // in the retract path, so the surfaces
    // cannot silently diverge again (V202Test
    // pins the absence of the home-only state).
    val retract = rememberCapsuleRetractIntercept(
        expanded, animatorScale)
    val morphTransition = androidx.compose.animation.core
        .updateTransition(retract.morphTarget,
            label = "capsuleMorph")
    // v210 (S2, capsule-v209-jump trace Q3):
    // the outgoing-branch plan latch. Driven
    // from the morph transition's own edges:
    // while an expansion flight runs, the
    // FIRST plan of the flight is held for
    // the mini branch (the SizeTransform's
    // initial-size content), so a republication
    // landing mid-flight cannot re-render or
    // re-measure the outgoing branch and
    // re-base the running size animation; at
    // settle (or a mid-flight flip back to
    // minimised, where the mini becomes the
    // incoming branch) the latch releases and
    // the branch consumes the current plan.
    // Overlay only in effect: the latch is
    // fed and read only when a host plan is
    // present; home passes none and its
    // branch never consults it.
    val miniOutgoingLatch = remember {
        CapsuleMiniOutgoingLatch() }
    LaunchedEffect(morphTransition.targetState,
            morphTransition.isRunning) {
        hostMiniPlan?.let { plan ->
            miniOutgoingLatch.onTransitionState(
                morphTransition.targetState,
                morphTransition.isRunning, plan) } }
    val consumedMiniPlan = hostMiniPlan?.let {
        miniOutgoingLatch.consumed(it) }
    LaunchedEffect(Unit) {
        // v199: the running report is the morph
        // OR the retract transform — the pancake
        // sequencing must wait out both.
        // v200: the report is not home-gated: the
        // overlay machine's Morph settle, the
        // pancake sequencing and the sheet->small
        // window swap all key off these edges on
        // both surfaces.
        // v202: the second disjunct is now the
        // SHARED intercept's progress — on the
        // overlay it is live for the first time,
        // so the sheet shrink waits out the
        // retract squash and lands after it,
        // exactly as the window model requires.
        snapshotFlow { morphTransition.isRunning ||
                retract.progress.isRunning }
            .distinctUntilChanged()
            .collect { running ->
                onMorphRunningChange(running) }
    }
    // v199/v202: retract cleanup keys off the
    // morph transition's settle AFTER a landing:
    // the instant swap has run, so the
    // landed/active flags can clear (the layer
    // already reads identity from morphTarget
    // == false — no progress snap is needed
    // here, and the next retract snaps to 1 at
    // its own start).
    LaunchedEffect(morphTransition.isRunning) {
        if (!morphTransition.isRunning)
            retract.onMorphSettled() }
    // v38 (Barney): returning to the launcher brings the
    // capsule OUT with an animation (it was squashed to its
    // edge pancake over the other app) — spring from the
    // dock-side edge, squashed flat, to full size.
    val summonScale = remember { Animatable(1f) }
    var wasForeground by remember {
        mutableStateOf(IslandState.launcherForeground.value) }
    val foregroundNow = IslandState.launcherForeground.value
    LaunchedEffect(foregroundNow) {
        val returning = foregroundNow && !wasForeground
        wasForeground = foregroundNow
        // v39 (Barney: flash on screen switch): spring out
        // ONLY when coming back from the edge pancake. If the
        // capsule was already full over the other app, it
        // simply stays full — no visible change. Critically
        // damped: the underdamped spring read as vibration.
        // v45: never stack this on the Library squash.
        if (homeSurface && returning &&
            IslandState.pancakeReturnPending.value &&
            !IslandState.libraryForeground.value &&
            IslandState.events.value.isNotEmpty()) {
            IslandState.pancakeReturnPending.value = false
            summonScale.snapTo(0.25f)
            // v40 (Barney: animation still vibrates on both
            // pancake and capsule): NO springs anywhere in
            // the capsule path and only ONE transform at a
            // time. A plain tween cannot overshoot, so it
            // cannot oscillate around the resting size.
            summonScale.animateTo(1f, tween(
                a11yAnimationDurationMs(300, animatorScale),
                easing = androidx.compose.animation.core
                    .FastOutSlowInEasing))
        }
    }
    // The single auto-minimise timer (auto-expanded only).
    val autoAt = IslandState.autoMinimiseAtMs.value
    LaunchedEffect(autoAt, modeExpanded) {
        if (modeExpanded && autoAt > 0L) {
            delay((autoAt - System.currentTimeMillis()).coerceAtLeast(0L))
            IslandState.autoMinimiseIfDue()
        }
    }
    // Media progress tick, expanded + playing only.
    // v105: either expanded bubble may hold the
    // playing media / call card while the global
    // selection sits in the other bubble, so tick on
    // ANY playing media or call, not just selected.
    var mediaTick by remember { mutableIntStateOf(0) }
    val anyPlayingMedia = events.any {
        it.isMedia && it.isPlaying }
    val anyCall = events.any { it.isCall }
    LaunchedEffect(expanded, anyPlayingMedia, anyCall) {
        // Media progress + call elapsed timer. v61
        // battery: 1x/sec (display is per-second; was
        // 2x/sec recomposing launcher + overlay).
        while ((expanded && anyPlayingMedia) || anyCall) {
            delay(1000); mediaTick++ }
    }

    // v145: the two content branches, rendered
    // through the proven AnimatedContent morph
    // below on BOTH surfaces — home and overlay
    // run this exact code.
    val capsuleContent:
        @Composable (Boolean) -> Unit =
        { isExpanded ->
                if (!isExpanded && events.isEmpty()) {
                    // v148: zero notifications, relevant
                    // For now pick — minimised pill
                    // (sparkle + app), tap expands to
                    // the card, swipe pancakes. Same
                    // pill geometry/border language as
                    // the notification bubble, purple
                    // suggested border, no clutter.
                    CapsuleIntentMiniPill(islandLeft)
                } else if (!isExpanded) {
                    // Minimised: up to 2 capsules. v29 second-
                    // capsule fix: two minis need ~132dp but the
                    // rail box was 92dp, so the second was
                    // clipped to an empty sliver (Barney). The
                    // pair now gets its full width, anchored so
                    // the dock-side capsule stays centred on the
                    // dock/search column and the second grows
                    // inward; a single capsule stays centred.
                    // v35 (Barney): two notifications SHARE
                    // one bubble with smaller icons, instead
                    // of two separate mini bubbles.
                    // v41 (Barney): bottom dock, any
                    // orientation — the minimised capsule
                    // is horizontally centred on the gap
                    // between the two search buttons. The
                    // rail box is twice the measured
                    // gap-centre offset from the right
                    // edge (nominal 2x60=120dp), so the
                    // centred bubble sits exactly on the
                    // gap, in launcher and overlay alike.
                    // v43: exact right-dock rail in every
                    // dock mode (bottom included).
                    // v77: one icon per app in the
                    // minimised bubble (no duplicate
                    // Clock icons); count badge instead.
                    // v141: one canonical order —
                    // live displayed, normal
                    // displayed, then the rest;
                    // identical slots expanded,
                    // minimised and pancake.
                    val ordered = capsuleCanonicalOrder(
                        events,
                        IslandState.selectedKey.value,
                        IslandState.lastLiveKey.value,
                        IslandState.lastNormalKey.value)
                    val appCounts = miniCapsuleApps(
                        ordered.map { it.pkg })
                    val shown = appCounts.take(2).map { (pkg, _) ->
                        ordered.first { it.pkg == pkg } }
                    val shownCounts = miniShownBadgeCounts(
                        shown, appCounts)
                    // v210 (S1): with a host plan,
                    // WHAT renders is the plan's
                    // content — the shown keys and
                    // their counts, published with
                    // the geometry in the host's
                    // beat and consumed through
                    // the S2 latch — NOT the live
                    // derivation above. The tap's
                    // selection writes can no
                    // longer re-render this branch
                    // ahead of the beat that flips
                    // the window and starts the
                    // morph (the v209 tap-time
                    // step). The keys resolve
                    // against the live events, so
                    // the rendered objects (icons,
                    // call timer) stay current;
                    // only the selection and the
                    // counts are the plan's. A
                    // plan whose keys no longer
                    // resolve (its events were
                    // dismissed inside the beat)
                    // falls back to the live
                    // derivation for that frame —
                    // the next beat republishes.
                    // Without a plan (home) none
                    // of this engages: the live
                    // derivation renders, exactly
                    // as it always has.
                    val activePlan = consumedMiniPlan
                        ?.takeIf {
                            it.shownKeys.isNotEmpty() }
                    val planShown = activePlan?.shownKeys
                        ?.mapNotNull { planKey ->
                            events.firstOrNull {
                                it.key == planKey } }
                    val usePlanContent =
                        !planShown.isNullOrEmpty()
                    val branchShown =
                        if (usePlanContent) planShown!!
                        else shown
                    val branchCounts =
                        if (usePlanContent)
                            activePlan!!.badgeCounts
                        else shownCounts
                    val branchTotal =
                        if (usePlanContent)
                            activePlan!!.totalCount
                        else appCounts.size
                    // v61/v69: bubble wider than the rail
                    // (2 icons + "+", call timer) keeps a
                    // 7dp dock edge inset (v83) and is never clipped:
                    // it centres in a container widened by
                    // twice the shift (the 92dp rail alone
                    // clipped the call timer to "0").
                    // v105: the plan counts everything
                    // rendered (badges, hour timer,
                    // fontScale) and caps at this
                    // surface, dropping overflow then
                    // badges before anything wraps — the
                    // same plan LauncherCapsule and the
                    // overlay window size by, so all
                    // three containers agree.
                    val miniBadgeCounts = shownCounts
                    val miniTimerText = shown
                        .firstOrNull { it.isCall }
                        ?.let { capsuleMiniTimerText(
                            it.callElapsedMs()) }
                    val miniFontScale =
                        LocalDensity.current.fontScale
                    // v209 (S1): with a host plan
                    // (overlay), the layout is the
                    // plan's — derived once by the
                    // host from this beat's inputs,
                    // the same object the window
                    // latch carries. Without one
                    // (home), the in-composition
                    // derivation below runs exactly
                    // as it always has.
                    // v210 (S2): the plan read here
                    // is the LATCHED consumption —
                    // during an expansion flight
                    // this stays the morph-start
                    // plan even if the host
                    // republishes mid-flight.
                    val miniLayout = consumedMiniPlan
                        ?.layout ?: miniCapsuleLayout(
                        shown.size, appCounts.size,
                        shown.any { it.isCall },
                        shown.any { it.isMedia },
                        badgeCounts = miniBadgeCounts,
                        timerText = miniTimerText,
                        fontScale = miniFontScale,
                        screenWidthDp = surfaceWidthDp
                            ?: capsuleConfig.screenWidthDp)
                    val railDp = miniLayout.containerWidthDp
                    // v84: wide bubble anchors its
                    // ACTUAL edge at the dock inset —
                    // centring on the width estimate
                    // left it ~4dp short of the dock
                    // edge (estimate over-counts).
                    // v103: narrower than the dock
                    // surface centres ON the dock centre.
                    // Width judged on what will actually
                    // render (dropped overflow/badges on
                    // a capped narrow surface excluded).
                    // v209 (S1): the judged width is
                    // the plan's bubble width when a
                    // plan is present (judged by the
                    // host with the plan's own drop
                    // decisions); home computes it
                    // here, as before.
                    val wideMini =
                        (consumedMiniPlan?.bubbleWidthDp
                            ?: miniBubbleWidthDp(
                        shown.size, appCounts.size,
                        shown.any { it.isCall },
                        shown.any { it.isMedia },
                        badgeCounts = miniBadgeCounts,
                        timerText = miniTimerText,
                        fontScale = miniFontScale,
                        showOverflow =
                            miniLayout.showOverflow,
                        showBadges = miniLayout.showBadges)) >=
                        DOCK_SURFACE_WIDTH_DP
                    // v209 (S3): the composition-side
                    // witness — at each morph
                    // transition start (the target
                    // flip), log the rail this branch
                    // consumed beside the plan's
                    // published width. Overlay only:
                    // no plan, no line — home's
                    // composition stays silent and
                    // unchanged. The pair agreeing
                    // in the log is the S1 acceptance
                    // made readable; a jump filmed
                    // while they agree re-opens the
                    // trace on the morph itself.
                    if (hostMiniPlan != null) {
                        val morphTarget =
                            morphTransition.targetState
                        LaunchedEffect(morphTarget) {
                            DiagLog.log(context,
                                capsuleMiniBranchRailDiagLine(
                                    railDp,
                                    hostMiniPlan.layout
                                        .containerWidthDp,
                                    morphTarget))
                        }
                    }
                    Box(Modifier.width(railDp.dp)
                        .padding(
                            start = if (wideMini && islandLeft)
                                CAPSULE_WIDE_EDGE_INSET_DP.dp
                                else 0.dp,
                            end = if (wideMini && !islandLeft)
                                CAPSULE_WIDE_EDGE_INSET_DP.dp
                                else 0.dp),
                        contentAlignment = when {
                            wideMini && islandLeft ->
                                Alignment.CenterStart
                            wideMini -> Alignment.CenterEnd
                            else -> Alignment.Center }) {
                        SharedMiniBubble(branchShown,
                            branchTotal,
                            islandLeft, tick = mediaTick,
                            counts = branchCounts,
                            showOverflow =
                                miniLayout.showOverflow,
                            showBadges =
                                miniLayout.showBadges)
                    }
                } else {
                    // v105 expanded (Barney): live
                    // action (call/media/ongoing) and
                    // normal notifications are TWO
                    // separate bubbles — live on top,
                    // normal below, gap between — each
                    // showing its own group's selected
                    // card with its own dots/X/actions/
                    // reply/media/call controls. A
                    // single group renders one bubble,
                    // same look. Geometry (Island.kt)
                    // clears the whole dock rail on a
                    // side dock so neither bubble nor
                    // its X sits over dock icons; the
                    // bottom dock keeps the settled
                    // inset + bottom reserve. Tap in
                    // the gap / outside retracts via
                    // the existing full-screen catcher
                    // behind this column (reply typing
                    // exempt); the AnimatedContent
                    // morph above stays the ONE
                    // expand/minimise animation.
                    val (liveGroup, normalGroup) =
                        capsuleBubbleGroups(events)
                    val liveEvent = capsuleGroupDisplayed(
                        liveGroup,
                        IslandState.selectedKey.value,
                        IslandState.lastLiveKey.value)
                    val normalEvent = capsuleGroupDisplayed(
                        normalGroup,
                        IslandState.selectedKey.value,
                        IslandState.lastNormalKey.value)
                    // v204 (Section 1): the footer slot
                    // exists only when the For now plan
                    // is non-empty — the bubbles' own
                    // null pattern above (a group with
                    // no displayed event passes null
                    // content), so an empty plan leaves
                    // no footer shell and no invisible
                    // swipe target in the column.
                    val footerPlan =
                        if (prefs.intentEngineEnabled &&
                            prefs.intentCapsuleEnabled &&
                            prefs.intentPausedUntil <=
                                System.currentTimeMillis())
                            capsuleFooterPlan()
                        else emptyList()
                    // v68: tap-to-open/long-press live
                    // only on each card's header (in
                    // CapsuleCardBody, opening that
                    // bubble's own event); buttons are
                    // siblings, never children of the
                    // card tap. Swipe (drag-only) stays
                    // bubble-wide: vertical cycles
                    // within that bubble's group only,
                    // edge/away swipe-out pancakes
                    // (never dismisses; ringing stays
                    // full — IslandState decides).
                    CapsuleExpandedBubbles(
                        islandLeft = islandLeft,
                        dockPosition = dockPosition,
                        screenWidthDp = surfaceWidthDp
                            ?: capsuleConfig.screenWidthDp,
                        screenHeightDp = surfaceHeightDp
                            ?: capsuleConfig.screenHeightDp,
                        // v199 C: cap from the real
                        // stack top (host-supplied),
                        // never the 72dp guess, so a
                        // tall stack caps + scrolls
                        // inside the screen on both
                        // surfaces identically.
                        topDp = stackTopDp ?: 72f,
                        liveModifier = Modifier.capsuleSwipe(
                            islandLeft,
                            onEdge = {
                                IslandState
                                    .swipeOutToPancake() },
                            onVertical = { dir ->
                                IslandState.swipeCardInGroup(
                                    dir, liveGroup = true) },
                            onAway = {
                                IslandState
                                    .swipeOutToPancake() },
                            eventKey = liveEvent?.key ?: "",
                            thresholdDp =
                                CAPSULE_EXPANDED_SWIPE_THRESHOLD_DP),
                        normalModifier =
                            Modifier.capsuleSwipe(
                            islandLeft,
                            onEdge = {
                                IslandState
                                    .swipeOutToPancake() },
                            onVertical = { dir ->
                                IslandState.swipeCardInGroup(
                                    dir, liveGroup = false) },
                            onAway = {
                                IslandState
                                    .swipeOutToPancake() },
                            eventKey = normalEvent?.key ?: "",
                            thresholdDp =
                                CAPSULE_EXPANDED_SWIPE_THRESHOLD_DP),
                        liveContent = liveEvent?.let { ev ->
                            val content:
                                @Composable () -> Unit = {
                                CapsuleBubbleCard(liveGroup,
                                    ev, islandLeft,
                                    mediaTick, liveGroup = true) }
                            content },
                        normalContent = normalEvent?.let { ev ->
                            val content:
                                @Composable () -> Unit = {
                                CapsuleBubbleCard(normalGroup,
                                    ev, islandLeft,
                                    mediaTick, liveGroup = false) }
                            content },
                        // v145: Intent smart card under
                        // the notification bubbles, inside
                        // the same scrollable column —
                        // notifications stay primary, the
                        // card never expands the capsule
                        // by itself and never squashes.
                        // v164: scrolling on the For
                        // now footer must not fall
                        // through to tap-outside.
                        // v204 (Section 1): onVertical
                        // cycles the footer's OWN types
                        // (CapsuleIntentState.swipeType)
                        // — pre-v204 it called
                        // swipeCardInGroup on the NORMAL
                        // notification group, so a drag
                        // at the scroll limit rearranged
                        // the cards above the footer
                        // (diagnosis Part A). Edge/Away
                        // stay swipeOutToPancake,
                        // identical to the bubbles.
                        footerModifier = Modifier.capsuleSwipe(
                            islandLeft,
                            onEdge = { IslandState
                                .swipeOutToPancake() },
                            onVertical = { dir ->
                                CapsuleIntentState
                                    .swipeType(dir) },
                            onAway = { IslandState
                                .swipeOutToPancake() },
                            thresholdDp =
                                CAPSULE_EXPANDED_SWIPE_THRESHOLD_DP,
                            eventKey = "intent-footer"),
                        footerContent =
                            if (footerPlan.isEmpty()) null
                            else ({ CapsuleIntentCard(
                                prefs, events,
                                islandLeft) }))
                }
        }
    // v35 (Barney): bubble APPEARING animation — scales up
    // from the dock-side top corner in whichever state the
    // user chose (minimised pop-up or auto-extended).
    AnimatedVisibility(visible = capsuleShown,
        // v39: overlay crossing from the launcher (already
        // displayed there) appears with NO enter animation.
        // v170: NO fade — layer alpha was the last
        // translucency driver over the solid card.
        enter = if (!animateAppear)
            androidx.compose.animation.EnterTransition.None
            else scaleIn(tween(a11yAnimationDurationMs(
                280, animatorScale)), initialScale = 0.55f,
                transformOrigin = TransformOrigin(
                    if (islandLeft) 0.08f else 0.92f, 0.1f)),
        exit = androidx.compose.animation
            .ExitTransition.None,
        modifier = modifier.graphicsLayer {
            // v40: one transform only — horizontal unsquash
            // from the edge (the pancake shape), no coupled
            // scaleY/translation fighting it.
            val sc = summonScale.value
            alpha = CAPSULE_LAYER_ALPHA
            scaleX = sc; scaleY = 1f
            transformOrigin = TransformOrigin(
                if (islandLeft) 0f else 1f, 0.5f)
        }) {
        // v29 (Barney: extended capsule sat in the MIDDLE of the
        // screen; animation clunky): ONE spring size animation
        // (no AnimatedContent scale fighting animateContentSize),
        // anchored to the dock-side edge of a full-width box so
        // it grows INWARD from that edge in launcher AND overlay
        // (the overlay window is wider than the card, and the
        // card used to sit at the window's start = mid-screen).
        // v43: no animateContentSize here — the inner
        // AnimatedContent SizeTransform is the ONE size
        // animation. Nesting both made the morph/pancake
        // run twice (Barney).
        if (capsuleShown) Box(Modifier.fillMaxWidth(),
            contentAlignment = if (islandLeft)
                Alignment.TopStart else Alignment.TopEnd) {
            // v35: smooth MORPH between the small bubble and
            // the extended bubble (and back) — crossfade +
            // scale from the dock-side corner while
            // animateContentSize springs the bounds.
            // v143: morphTransition.AnimatedContent —
            // the same transition whose isRunning is
            // reported above, so sequencing/window
            // shrink key off the real morph, and a
            // refresh/raise recomposition with an
            // unchanged target replays nothing.
            // v190: OVERLAY ONLY — the morph is
            // replaced by the transform rebuild
            // (CapsuleOverlayTransformContent in
            // IslandOverlay.kt; frame-proven
            // hold->cut, see the investigation).
            // Home runs the morph below exactly
            // as before, byte for byte.
            // v200 (Barney 13:21 + his v199 video,
            // frame-analysed in HANDOVER): the
            // v190/v199 overlay transform is
            // DELETED. Its frames were a hold, a
            // full-size slide-in and a cut at
            // ~3/4 of the retract — a layer scale
            // shuttling between two windows can
            // never be the home motion. The
            // overlay now runs THIS morph, the
            // home code path itself: while any
            // expand/retract is in flight the
            // capsule lives in the full-screen
            // sheet (IslandOverlay), so the pill
            // is a layout element inside this
            // same composition at its screen
            // position and the morph interpolates
            // the one composition's bounds —
            // identical driver, identical rects.
            // The small exact-rect window is used
            // only at rest, and the swap lands on
            // the morph's settled frame, whose
            // pill rect is identical in both
            // geometries (see HANDOVER v200).
            // v202 (differential audit): the v200
            // paragraph above is true of EXPAND
            // only. For RETRACT the overlay ran
            // this morph while home ran the v199-B
            // intercept — different drivers in the
            // same build. The retract is now the
            // shared CapsuleRetractIntercept on
            // both surfaces (see the driver above
            // and IslandOverlay.kt); this morph
            // still runs the expand on both, and a
            // retract only as the born-expanded
            // fallback the intercept itself
            // decides.
            // v199 B: the morph, wrapped in the
            // retract transform layer. The layer
            // is identity unless a retract is live
            // (intercept active + target still
            // expanded), so the expand path renders
            // exactly as before; during a retract
            // it scales the natural-size expanded
            // content into the pill's bounds,
            // anchored at the dock-edge top corner.
            // v202: the layer reads the SHARED
            // intercept (CapsuleRetractIntercept)
            // on both surfaces — pre-v202 its gates
            // could only be set on the homeSurface
            // path, so on the overlay the layer was
            // always identity and the overlay
            // retract was the plain morph. That
            // divergence is the fault the
            // differential audit named; it is gone
            // by construction now.
            Box(Modifier.align(
                    if (islandLeft) Alignment.TopStart
                    else Alignment.TopEnd)
                .graphicsLayer {
                    if (retract.layerEngaged) {
                        scaleX = retract.layerScaleX()
                        scaleY = retract.layerScaleY()
                        transformOrigin =
                            TransformOrigin(
                                if (islandLeft) 0f
                                else 1f, 0f)
                    }
                }) {
            morphTransition.AnimatedContent(
                // v148: explicit dock-edge placement
                // in the outer box too — no alignment
                // in the morph path is left to a
                // default (centre) anywhere.
                modifier = Modifier,
                // v101 (Barney video): closing flew in a
                // top curve. AnimatedContent defaults to
                // centre alignment, so the shrinking card
                // travelled around its centre while the
                // outer box anchored it top-end — an arc.
                // Anchor the morph to the top dock-side
                // corner (where the bubble rests) and use
                // ONE plain tween: no spring overshoot,
                // direct morph to bubble/pancake.
                contentAlignment = if (islandLeft)
                    Alignment.TopStart else Alignment.TopEnd,
                // v125/v143: ONE animation (Island.kt
                // CAPSULE_MORPH_*): clipped size morph
                // only, NO crossfade. The v126/v140
                // fade co-drew the incoming pill at
                // its final corner while the outgoing
                // cards faded below it — the duplicate
                // in Barney's v142 overlay video.
                // Content swaps once: expand at morph
                // start (cards revealed by growing
                // clipped bounds, proven home path),
                // retract at morph end (cards opaque
                // inside shrinking clipped bounds,
                // pill appears only at final bounds).
                transitionSpec = {
                    // v199 B: the landing swap after
                    // a retract transform is INSTANT
                    // (1ms, no delay) — the transform
                    // already carried the stack to
                    // the pill's bounds, so the morph
                    // must not run a second motion
                    // underneath it. Every other
                    // transition (expand above all)
                    // uses the spec exactly as
                    // before.
                    // v202: the landing swap is the
                    // shared intercept's, so it now
                    // fires on the overlay too —
                    // pre-v202 the landed flag could
                    // never be true there.
                    val landingSwap = retract.landed &&
                        initialState && !targetState
                    val swapDelayMs = if (landingSwap)
                        0 else
                        a11yAnimationDurationMs(
                            capsuleMorphContentSwapDelayMs(
                                initialState, targetState),
                            animatorScale)
                    val sizeTransform =
                        androidx.compose.animation
                            .SizeTransform(
                                clip = CAPSULE_MORPH_CLIP)
                            { _, _ ->
                                tween(
                                    if (landingSwap) 1
                                    else
                                    a11yAnimationDurationMs(
                                        CAPSULE_MORPH_TWEEN_MS,
                                        animatorScale),
                                    easing =
                                    androidx.compose.animation
                                        .core
                                        .FastOutSlowInEasing) }
                    // v173: NO fade (solid). v184:
                    // actually APPLY swapDelayMs -
                    // it was dead code (both branches
                    // None), so retract swapped cards
                    // to pill on frame one. Incoming
                    // held at scale 0 and outgoing at
                    // scale 1 for the delay, then a
                    // 1ms swap at morph end; expand
                    // (delay 0) swaps at start as
                    // before. No alpha anywhere.
                    ContentTransform(
                        scaleIn(tween(1,
                            delayMillis = swapDelayMs),
                            initialScale =
                            capsuleMorphIncomingInitialScale(
                                swapDelayMs),
                            transformOrigin =
                            TransformOrigin(
                                if (islandLeft) 0f else 1f,
                                0f)),
                        scaleOut(tween(1,
                            delayMillis = swapDelayMs),
                            targetScale =
                            capsuleMorphOutgoingTargetScale(
                                swapDelayMs),
                            transformOrigin =
                            TransformOrigin(
                                if (islandLeft) 0f else 1f,
                                0f)),
                        sizeTransform = sizeTransform)
                }) { isExpanded ->
                    // v199 B: passive size recorders
                    // for the retract transform
                    // (read only inside its layer
                    // lambda; they size nothing).
                    // v202: they feed the shared
                    // intercept on both surfaces.
                    // v203: the minimised branch's
                    // recorder ALSO reports the
                    // layout itself — it is the
                    // landing the overlay's sheet
                    // shrink waits to see presented
                    // (CapsuleLandingGate); during
                    // an intercept retract this
                    // branch is composed only at
                    // the landing flip, so the
                    // report is the landing's own.
                    Box(Modifier.onSizeChanged {
                        retract.recordSize(
                            isExpanded, it)
                        if (!isExpanded)
                            onMinimisedBranchLaidOut() }
                        // v212: the witness
                        // observer rides the
                        // MINIMISED branch only,
                        // and only when a host
                        // consumes it (the
                        // overlay): the branch's
                        // layout rect in window
                        // coordinates + the
                        // presentation state
                        // read at that layout.
                        // onGloballyPositioned
                        // fires when the layout
                        // coordinates change —
                        // a resting branch
                        // reports once, a moving
                        // one reports its travel,
                        // which is exactly the
                        // witness's job. Home
                        // passes no consumer:
                        // its chain is the
                        // pre-v212 one, unchanged.
                        .then(if (!isExpanded &&
                                onMinimisedBranchWitness !=
                                    null)
                            Modifier
                                .onGloballyPositioned {
                                    coords ->
                                    val pos = coords
                                        .positionInWindow()
                                    onMinimisedBranchWitness
                                        ?.invoke(
                                            CapsuleBranchWitness(
                                                windowX =
                                                    pos.x.toInt(),
                                                windowY =
                                                    pos.y.toInt(),
                                                width =
                                                    coords.size.width,
                                                height =
                                                    coords.size.height,
                                                shown =
                                                    capsuleShown,
                                                morphTarget =
                                                    retract.morphTarget,
                                                landed =
                                                    retract.landed,
                                                layerEngaged =
                                                    retract.layerEngaged,
                                                appearArmed =
                                                    animateAppear))
                                }
                            else Modifier)) {
                        capsuleContent(isExpanded) }
                }
            }
            }
        }
}

/** v105: one expanded bubble's card row — its
 *  group's scroll dots on the side OPPOSITE the
 *  screen edge (v35) plus the existing card body
 *  (header tap opens THIS bubble's event, X/actions/
 *  reply/media/call controls inside). The bubble
 *  surface + 12dp padding are CapsuleExpandedBubbles'
 *  shell in Island.kt. v69: one card body rendered
 *  once per bubble, no crossfade of old + new cards;
 *  height changes animate size only. */
@Composable
private fun CapsuleBubbleCard(group: List<IslandEvent>,
                              ev: IslandEvent,
                              islandLeft: Boolean,
                              mediaTick: Int,
                              liveGroup: Boolean = false) {
    Row(Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically) {
        if (group.size > 1 && !islandLeft)
            CapsuleDots(group.size,
                capsuleGroupIndex(group, ev))
        // v125: no nested animateContentSize — the
        // outer clipped morph is the one size
        // animation (stacking them ghosted, see
        // CAPSULE_MORPH_* in Island.kt).
        Box(Modifier.weight(1f)) {
            CapsuleCardBody(ev, mediaTick,
                groupSize = group.size,
                groupIndex = capsuleGroupIndex(group, ev),
                liveGroup = liveGroup)
        }
        if (group.size > 1 && islandLeft)
            CapsuleDots(group.size,
                capsuleGroupIndex(group, ev))
    }
}

/** v35 vertical scroll indicator dots for the extended
 *  capsule, placed opposite the screen edge.
 *  v204: shared with the For now footer (IntentUi.kt),
 *  which renders its dots by this same composable —
 *  one indicator for every cycling card in the stack. */
@Composable
fun CapsuleDots(count: Int, selectedIndex: Int) {
    val theme = LocalDuoTheme.current
    Column(horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 4.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = tr("Notification") +
                    " " + a11yPositionDescription(
                        selectedIndex, count, tr("of")) }) {
        val window = capsuleDotsWindow(count, selectedIndex)
        if (window.first > 0) Text("\u2303",
            color = theme.onIsland.copy(alpha = .5f),
            fontSize = 10.sp, lineHeight = 10.sp)
        for (i in window) {
            Box(Modifier.padding(vertical = 2.5.dp)
                .size(if (i == selectedIndex) 7.dp else 6.dp)
                .clip(CircleShape)
                .background(theme.onIsland.copy(
                    alpha = if (i == selectedIndex) .95f else .35f)))
        }
        if (window.last < count - 1) Text("\u2304",
            color = theme.onIsland.copy(alpha = .5f),
            fontSize = 10.sp, lineHeight = 10.sp)
    }
}

/** v35 (Barney): minimised capsule is ONE shared bubble —
 *  up to two notifications share it with smaller icons.
 *  Tap an icon to extend that event. v103: swiping the
 *  bubble out pancakes it — never dismisses; X dismisses. */
/** v161 (Barney): minimised For now capsule is
 *  ICON-SIZED, same as a notification — one 22dp
 *  icon in the same pill, centred in the same 92dp
 *  rail on the dock column. No label, no sparkle
 *  row: the purple suggested border is the mark.
 *  The name/host lives in the expanded card and in
 *  the accessibility label. Container/window agree
 *  (home + overlay read this one width). */
const val CAPSULE_INTENT_MINI_WIDTH_DP =
    CAPSULE_RAIL_WIDTH_DP

@Composable
private fun CapsuleIntentMiniPill(islandLeft: Boolean) {
    val theme = LocalDuoTheme.current
    val pick = CapsuleIntentState.pick
    // v153: browsing-only For now pick has no app
    // icon; the sparkle alone, icon-sized, is it.
    val browsing = if (pick == null)
        BrowsingForNowState.pick ?: return else null
    val app = pick?.first
    Box(Modifier.width(CAPSULE_INTENT_MINI_WIDTH_DP.dp),
        contentAlignment = Alignment.Center) {
        CapsuleSolidSurface(shape = RoundedCornerShape(50),
            cornerRadiusDp = 999f,
            borderColor = BookAiPurple,
            borderWidth = 1.5.dp,
            modifier = Modifier
                .capsuleSwipe(islandLeft,
                    onEdge = {
                        IslandState.swipeOutToPancake() },
                    onVertical = {
                        IslandState.swipeOutToPancake() },
                    onAway = {
                        IslandState.swipeOutToPancake() },
                    thresholdDp = 26f,
                    eventKey = if (app != null)
                        "intent:" + app.packageName
                        else "browsing:" + browsing!!.host)
                .clickable {
                    IslandState.expandIntentCapsule() }
                .a11yButton(
                    label = tr("For now") + " \u00b7 " +
                        (app?.label ?: browsing!!.host),
                    stateDescription = a11yJoinDescription(
                        listOf(tr("Live Capsule"),
                            tr("Minimised"))),
                    onClickLabel = tr("Expand"),
                    customActions = listOf(
                        tr("Minimise to edge") to {
                            IslandState
                                .swipeOutToPancake() })) {
                    IslandState.expandIntentCapsule() }) {
            // Same metrics as SharedMiniBubble's
            // single-icon item: 22dp icon in a 26dp
            // row, 10/9dp pill padding.
            Box(Modifier.padding(
                    horizontal = 10.dp, vertical = 9.dp)
                .heightIn(min = 26.dp)
                .padding(horizontal = 2.dp),
                contentAlignment = Alignment.Center) {
                if (app != null)
                    // v202 Item T (Barney 14:51):
                    // the icon must NOT launch —
                    // AppIcon's own tap detector
                    // sits inside the pill surface's
                    // clickable and consumed the tap
                    // first, so with no notifications
                    // (this pill is the whole
                    // capsule) a tap opened the
                    // suggested app instead of
                    // expanding to the For now
                    // cards. The override routes the
                    // icon's tap to the same expand
                    // as the pill body.
                    AppIcon(app, showLabel = false,
                        onLongPress = {},
                        iconSize = 22f,
                        dragManaged = true,
                        suggested = true,
                        a11yEnabled = false,
                        onTapOverride = {
                            IslandState
                                .expandIntentCapsule() })
                else
                    DuoGlyph("sparkle", BookAiPurple,
                        22.dp)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SharedMiniBubble(shown: List<IslandEvent>,
                             total: Int, islandLeft: Boolean,
                             tick: Int = 0,
                             counts: List<Int> = emptyList(),
                             // v105 narrow-surface plan
                             // (miniCapsuleLayout): drop
                             // overflow, then badges,
                             // before anything wraps.
                             showOverflow: Boolean = true,
                             showBadges: Boolean = true) {
    val theme = LocalDuoTheme.current
    val miniContext = LocalContext.current
    val first = shown.firstOrNull() ?: return
    CapsuleSolidSurface(shape = RoundedCornerShape(50),
            cornerRadiusDp = 999f,
        borderColor = theme.border,
        modifier = Modifier
            .capsuleSwipe(islandLeft,
                onEdge = { IslandState.swipeOutToPancake() },
                onVertical = {
                    IslandState.swipeOutToPancake() },
                onAway = { IslandState.swipeOutToPancake() },
                thresholdDp = 26f, eventKey = first.key)
            // v210 Addendum A (capsule-mini-
            // touchregion trace §5 S1, Barney
            // 26 Dec 11:23): the pill BODY is a
            // tap target. Pre-v210 the only
            // targets were the per-event icon
            // rows (~26x26dp each) — the
            // padding bands, the inter-icon
            // gaps and the "+N" overflow text
            // were touch-dead, about two-thirds
            // of the pill's area, identically
            // on home and overlay (this shared
            // component). The container now
            // carries the pill's own meaning —
            // expand, selecting the displayed
            // event (first.key, the same key
            // capsuleSwipe already uses) — and
            // nested-clickable hit order keeps
            // the rows' meanings: a tap landing
            // on an icon row hits that row's
            // own handler (expand selecting
            // THAT event; its long-press still
            // dismisses it); the container only
            // ever sees taps no child claimed.
            // NO container long-press: dismiss
            // keeps its per-event meaning on
            // the rows alone. The pairing with
            // capsuleSwipe is the rows' own
            // pairing one level up (the swipe
            // detector consumes nothing before
            // a swipe fires; drag slop cancels
            // the clickable) — swipe-to-pancake
            // is untouched, and no visual,
            // geometry, plan or morph code
            // changes. A11y, per the trace's
            // guidance: the container gets NO
            // role and NO label of its own and
            // the rows' labelled buttons are
            // untouched — the container is a
            // touch target, not a competing
            // TalkBack stop (its plain onClick
            // semantics carries no description;
            // flagged in the HANDOVER).
            .combinedClickable(
                onClick = {
                    IslandState.tapMinimised(
                        first.key) })) {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp,
                Alignment.CenterHorizontally),
            modifier = Modifier.padding(
                horizontal = 10.dp, vertical = 9.dp)) {
            shown.forEachIndexed { idx, ev ->
                androidx.compose.runtime.key(ev.key) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clip(RoundedCornerShape(50))
                        .combinedClickable(
                            onClick = {
                                IslandState.tapMinimised(ev.key) },
                            onLongClick = {
                                IslandState.dismiss(ev) })
                        // v136: minimised capsule as a
                        // labelled button; custom actions
                        // mirror swipe-out (pancake, never
                        // dismiss) and long-press (capsule-
                        // only dismiss), plus open app.
                        .a11yButton(
                            label = ev.appLabel,
                            stateDescription =
                                a11yJoinDescription(listOf(
                                    tr("Live Capsule"),
                                    tr("Minimised"),
                                    counts.getOrElse(idx) { 1 }
                                        .takeIf { it > 1 }?.let {
                                            a11yCountDescription(
                                                it,
                                                tr("notification"),
                                                tr("notifications")) },
                                    if (ev.isCall) tr("Call")
                                        else null,
                                    if (ev.isMedia)
                                        tr(if (ev.isPlaying)
                                            "Playing" else "Paused")
                                        else null)),
                            onClickLabel = tr("Expand"),
                            onLongClickLabel =
                                tr("Dismiss capsule"),
                            customActions = listOf(
                                tr("Open app") to {
                                    IslandState.openEvent(
                                        miniContext, ev) },
                                tr("Minimise to edge") to {
                                    IslandState
                                        .swipeOutToPancake() },
                                tr("Dismiss capsule") to {
                                    IslandState.dismiss(ev) }),
                            onLongClick = {
                                IslandState.dismiss(ev) }) {
                            IslandState.tapMinimised(ev.key) }
                        .heightIn(min = 26.dp).padding(horizontal = 2.dp)) {
                    if (ev.icon != null) Image(ev.icon, null,
                        Modifier.size(22.dp)
                            .clip(currentIconShape()))
                    else Box(Modifier.size(22.dp).clip(CircleShape)
                        .background(theme.onIsland.copy(alpha = .18f)),
                        contentAlignment = Alignment.Center) {
                        Text(ev.appLabel.take(1),
                            color = theme.onIsland, fontSize = 11.sp,
                            fontWeight = FontWeight.Bold)
                    }
                    val appCount = counts.getOrElse(idx) { 1 }
                    if (showBadges && appCount > 1 &&
                        !ev.isCall && !ev.isMedia) {
                        Spacer(Modifier.width(3.dp))
                        // v105: plain single-line
                        // no-wrap badge (Island.kt).
                        CapsuleMiniCountText(appCount)
                    }
                    // v37 (Barney): no dot in the minimised
                    // capsule — the app logo sits centred on
                    // its own. Call timer / media state stay.
                    if (ev.isCall || ev.isMedia)
                        Spacer(Modifier.width(4.dp))
                    if (ev.isCall) {
                        val t = tick
                        // v105 (Barney): +N back to its
                        // exact pre-v104 plain rendering;
                        // only the timer is centred to
                        // match it (CapsuleMiniTimerText,
                        // single-line no-wrap so h:mm:ss
                        // widens the bubble, never wraps).
                        CapsuleMiniTimerText(
                            capsuleMiniTimerText(
                                ev.callElapsedMs()))
                    } else if (ev.isMedia) {
                        // v75: drawn glyph in a box exactly
                        // the icon height (22dp), geometry
                        // centred on the box midline — the
                        // old Text triangle sat off centre
                        // vertically from font padding.
                        Canvas(Modifier.size(
                            width = 12.dp, height = 22.dp)) {
                            val u = minOf(size.width / 16f,
                                size.height / 24f)
                            val x0 = (size.width - 24f * u) / 2f
                            val y0 = (size.height - 24f * u) / 2f
                            // v101 (Barney): minimised
                            // pictogram shows CURRENT state
                            // — playing = play triangle,
                            // paused = pause bars —
                            // deliberately opposite the
                            // expanded button (which shows
                            // the action: pause/play).
                            if (ev.isPlaying) {
                                val pts = mediaPlayTriangle24()
                                val path =
                                    androidx.compose.ui.graphics
                                        .Path().apply {
                                    moveTo(x0 + pts[0].first * u,
                                        y0 + pts[0].second * u)
                                    lineTo(x0 + pts[1].first * u,
                                        y0 + pts[1].second * u)
                                    lineTo(x0 + pts[2].first * u,
                                        y0 + pts[2].second * u)
                                    close() }
                                drawPath(path, theme.onIsland)
                            } else mediaPauseBars24().forEach { b ->
                                drawRect(theme.onIsland,
                                    androidx.compose.ui.geometry
                                        .Offset(x0 + b[0] * u,
                                            y0 + b[1] * u),
                                    androidx.compose.ui.geometry
                                        .Size(b[2] * u, b[3] * u))
                            }
                        }
                    }

                }
                }
            }
            // v105: exact pre-v104 +N rendering,
            // single-line no-wrap; dropped only on a
            // capped narrow surface (showOverflow).
            CapsuleMiniOverflowText(total,
                show = showOverflow)
        }
    }
}

/** Swipe handling, plain and single-purpose: drag past 48dp in
 *  the dominant direction fires once — towards the dock edge =
 *  onEdge, vertical = onVertical(+1 up/next, -1 down/previous).
 *  Taps and long-presses are combinedClickable's job; drag slop
 *  cancels them, so nothing competes. */
fun Modifier.capsuleSwipe(islandLeft: Boolean,
                                  onEdge: () -> Unit,
                                  onVertical: (Int) -> Unit,
                                  onAway: () -> Unit = {},
                                  thresholdDp: Float = 40f,
                                  // v54 ROOT CAUSE (Barney: last
                                  // capsule cannot be cancelled):
                                  // pointerInput captures its
                                  // lambdas from the composition
                                  // that created it. The minimised
                                  // bubble's onEdge closed over
                                  // the FIRST event, so after
                                  // dismissing down to one capsule
                                  // every swipe re-dismissed the
                                  // already-gone event and the
                                  // last one stayed. Keying the
                                  // detector on the event key
                                  // recreates it per capsule.
                                  eventKey: String = ""): Modifier =
    this.pointerInput(islandLeft, thresholdDp, eventKey) {
        // v198: raw displacement detector (the
        // pancake-drag pattern), replacing
        // detectDragGestures. On device the old
        // detector only recognised a very
        // deliberate FAST swipe: its drag
        // tracking rides the main pass, so over
        // the overlay (events forwarded through
        // the touch proxy) and inside the
        // scrollable expanded stack its slop /
        // consumption bookkeeping dropped slow
        // drags. This detector measures TOTAL
        // displacement from the finger-down
        // point on every move — velocity plays
        // no part — and decides via the pure
        // capsuleSwipeDecision. Discipline:
        // nothing is consumed before the swipe
        // fires (taps and long-press stay
        // combinedClickable's); a move that
        // arrives already consumed means the
        // expanded stack's scroll won, so the
        // detector aborts (scroll-wins is a
        // settled rule); after firing, the
        // rest of the gesture is consumed so
        // nothing else can act on its tail.
        // v203: the bookkeeping lives in the
        // pure CapsuleSwipeTracker (Island.kt)
        // and this loop is only its pointer
        // adapter — same order of checks, same
        // consumption points, so the behaviour
        // is unchanged and the logic the tests
        // execute is the logic that runs here.
        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = false)
            val tracker = CapsuleSwipeTracker(
                islandLeft, thresholdDp)
            while (true) {
                val ev = awaitPointerEvent()
                val change = ev.changes.firstOrNull {
                    it.id == down.id } ?: break
                if (change.changedToUp() ||
                        !change.pressed) break
                if (tracker.fired) {
                    change.consume(); continue }
                val action = tracker.onMove(
                    (change.position.x -
                        down.position.x) / density,
                    (change.position.y -
                        down.position.y) / density,
                    change.isConsumed)
                if (tracker.aborted) break
                when (action) {
                    CapsuleSwipeAction.Edge -> {
                        change.consume(); onEdge() }
                    // v103: swipe away from the
                    // edge is also a swipe-out.
                    CapsuleSwipeAction.Away -> {
                        change.consume(); onAway() }
                    CapsuleSwipeAction.VerticalUp -> {
                        change.consume(); onVertical(1) }
                    CapsuleSwipeAction.VerticalDown -> {
                        change.consume(); onVertical(-1) }
                    CapsuleSwipeAction.None,
                    null -> { }
                }
            }
        }
    }

/** Expanded card content: app, title, text; media live activity
 *  gets progress + transport controls (priority over plain
 *  notifications is in IslandState ordering). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CapsuleCardBody(ev: IslandEvent, mediaTick: Int,
                            groupSize: Int = 1,
                            groupIndex: Int = 0,
                            liveGroup: Boolean = false) {
    val theme = LocalDuoTheme.current
    val cardContext = LocalContext.current
    // v68 inline reply (RemoteInput) state, per card.
    var replyAction by remember(ev.key) {
        mutableStateOf<CapsuleAction?>(null) }
    Column {
        // v58 (Barney): header row fills the card so the
        // close button sits at the same edge distance as
        // the action (Reply) row below it — it used to
        // wrap the text and sit well inset.
        // v68: tap-to-open / long-press-minimise live ONLY
        // on this header row (icon + texts). The close
        // button, action buttons and media controls are
        // siblings outside it, so their taps can never be
        // claimed by the card tap (Barney: End call just
        // opened the app).
        Row(Modifier.fillMaxWidth()) {
          Row(Modifier.weight(1f)
              .combinedClickable(
                  // v105: open THIS bubble's event —
                  // with two bubbles the tapped card
                  // need not be the global selection.
                  onClick = {
                      IslandState.openEvent(cardContext, ev) },
                  onLongClick = { IslandState.minimise() })
              // v136: expanded card header as one labelled
              // button (app + title + text read together);
              // custom actions mirror long-press minimise,
              // swipe-out pancake, the X, and the vertical
              // card swipe (looping within this bubble).
              .a11yButton(
                  label = a11yJoinDescription(listOf(
                      ev.appLabel, ev.title, ev.text)),
                  stateDescription =
                      a11yJoinDescription(listOf(
                          tr("Live Capsule"),
                          tr("Expanded"),
                          if (groupSize > 1)
                              tr("Notification") + " " +
                                  a11yPositionDescription(
                                      groupIndex, groupSize,
                                      tr("of"))
                              else null)),
                  onClickLabel = tr("Open app"),
                  onLongClickLabel = tr("Minimise"),
                  customActions = buildList {
                      add(tr("Minimise") to {
                          IslandState.minimise() })
                      add(tr("Minimise to edge") to {
                          IslandState.swipeOutToPancake() })
                      add(tr("Dismiss notification") to {
                          Haptics.toggle()
                          IslandState.dismiss(ev,
                              cancelShade = true) })
                      if (groupSize > 1) {
                          add(tr("Next notification") to {
                              IslandState.swipeCardInGroup(
                                  1, liveGroup) })
                          add(tr("Previous notification") to {
                              IslandState.swipeCardInGroup(
                                  -1, liveGroup) })
                      }
                  },
                  onLongClick = { IslandState.minimise() }) {
                  IslandState.openEvent(cardContext, ev) },
              verticalAlignment = Alignment.CenterVertically) {
            if (ev.icon != null) Image(ev.icon, null,
                Modifier.size(42.dp).clip(currentIconShape()))
            else Box(Modifier.size(42.dp).clip(currentIconShape())
                .background(theme.onIsland.copy(alpha = .18f)),
                contentAlignment = Alignment.Center) {
                Text(ev.appLabel.take(1), color = theme.onIsland,
                    fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(ev.appLabel.uppercase(),
                        color = theme.onIsland.copy(alpha = .55f),
                        fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.a11yClear())
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.size(6.dp).clip(CircleShape)
                        .background(Color(0xFF4DA3FF)))
                }
                if (ev.title.isNotBlank()) Text(ev.title,
                    color = theme.onIsland, fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                        .a11yClear())
                if (ev.text.isNotBlank() && ev.text != ev.title)
                    Text(ev.text,
                        color = theme.onIsland.copy(alpha = .82f),
                        fontSize = 13.sp, maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 1.dp)
                            .a11yClear())
            }
          }
            // v54: explicit cancel on the expanded card —
            // dismisses this capsule only (notification stays
            // in the shade), including when it is the last one.
            // v136: 48dp target around the same 32dp
            // circle (visual unchanged).
            Box(Modifier.align(Alignment.CenterVertically)
                    .width(48.dp).height(42.dp)
                    .clickable { Haptics.toggle()
                        IslandState.dismiss(ev, cancelShade = true) }
                    .a11yMergedButton(
                        tr("Cancel this Live Capsule")) {
                        Haptics.toggle()
                        IslandState.dismiss(ev,
                            cancelShade = true) },
                contentAlignment = Alignment.CenterEnd) {
                Box(Modifier.size(32.dp).clip(CircleShape)
                    .background(theme.onIsland.copy(alpha = .14f)),
                    contentAlignment = Alignment.Center) {
                    DuoGlyph("close", theme.onIsland, 15.dp)
                }
            }
        }
        if (ev.isCall) {
            val tick = mediaTick // recompose for the live timer
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape)
                    .background(Color(0xFF66BB6A)))
                Spacer(Modifier.width(7.dp))
                Text(tr("Call \u00b7 ") +
                    formatMediaTime(ev.callElapsedMs()),
                    color = theme.onIsland, fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold)
            }
        }
        if (ev.actions.isNotEmpty())
            CapsuleActionRow(ev) { replyAction = it }
        replyAction?.let { action ->
            CapsuleReplyRow(ev, action) { replyAction = null }
        }
        if (ev.isMedia) {
            val tick = mediaTick // recompose for live progress
            Spacer(Modifier.height(10.dp))
            if (ev.durationMs > 0) {
                Box(Modifier.fillMaxWidth().height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(theme.onIsland.copy(alpha = .22f))) {
                    Box(Modifier.fillMaxWidth(ev.progressFraction())
                        .height(4.dp).clip(RoundedCornerShape(50))
                        .background(if (ev.appColour != 0)
                            Color(ev.appColour)
                            else themeAccentForCapsule()))
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatMediaTime(ev.livePositionMs()),
                        color = theme.onIsland.copy(alpha = .65f),
                        fontSize = 11.sp)
                    Text(formatMediaTime(ev.durationMs),
                        color = theme.onIsland.copy(alpha = .65f),
                        fontSize = 11.sp)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                MediaCapsuleButton("prev") {
                    IslandState.noteLiveInteraction(); ev.mediaControls?.previous(); Haptics.toggle() }
                Spacer(Modifier.width(18.dp))
                MediaCapsuleButton(
                    if (ev.isPlaying) "pause" else "play",
                    big = true, brandColour = ev.appColour) {
                    IslandState.noteLiveInteraction(); ev.mediaControls?.playPause(ev.isPlaying)
                    Haptics.toggle() }
                Spacer(Modifier.width(18.dp))
                MediaCapsuleButton("next") {
                    IslandState.noteLiveInteraction(); ev.mediaControls?.next(); Haptics.toggle() }
            }
        }
    }
}

@Composable
private fun CapsuleActionRow(ev: IslandEvent,
                             onReply: (CapsuleAction) -> Unit) {
    val theme = LocalDuoTheme.current
    val cardContext = LocalContext.current
    if (ev.actions.isNotEmpty()) {
        // v29 notification actions (Answer / Decline / Hang
        // up / Mute / Reply...). v68: dispatched through
        // IslandState.performAction — the action's own
        // PendingIntent only, never the card tap. Reply
        // with RemoteInput opens the inline field below
        // instead of the app.
        Row(Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement =
                Arrangement.spacedBy(8.dp)) {
            ev.actions.forEach { action ->
                val kind = capsuleActionKind(action.label,
                    action.semanticAction,
                    !action.remoteInputs.isNullOrEmpty())
                val danger = kind == CapsuleActionKind.EndCall
                Surface(shape = RoundedCornerShape(50),
                    color = if (danger) Color(0xFFE53935)
                        else theme.onIsland.copy(alpha = .16f),
                    modifier = Modifier.weight(1f)
                        .clickable {
                            Haptics.toggle()
                            if (kind == CapsuleActionKind.Reply &&
                                !action.remoteInputs.isNullOrEmpty())
                                onReply(action)
                            else IslandState.performAction(
                                cardContext, ev, action)
                        }
                        .a11yMergedButton(action.label) {
                            Haptics.toggle()
                            if (kind == CapsuleActionKind.Reply &&
                                !action.remoteInputs.isNullOrEmpty())
                                onReply(action)
                            else IslandState.performAction(
                                cardContext, ev, action)
                        }) {
                    Text(action.label,
                        color = if (danger) Color.White
                            else theme.onIsland,
                        // v70: 3+ actions / long labels
                        // shrink before ellipsising.
                        fontSize = when {
                            ev.actions.size >= 3 &&
                                action.label.length > 10 -> 11.sp
                            action.label.length > 16 -> 11.sp
                            action.label.length > 12 -> 12.sp
                            else -> 13.sp },
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(
                            horizontal = 8.dp, vertical = 9.dp))
                }
            }
        }
    }
}

@Composable
private fun CapsuleReplyRow(ev: IslandEvent, action: CapsuleAction,
                            onSent: () -> Unit) {
    val theme = LocalDuoTheme.current
    val cardContext = LocalContext.current
    var replyText by remember(ev.key) { mutableStateOf("") }
    val replyFocus = remember { FocusRequester() }
    LaunchedEffect(action) {
        IslandState.setReplyEditing(true)
        delay(120)
        try { replyFocus.requestFocus() } catch (e: Exception) { }
    }
    DisposableEffect(ev.key) {
        onDispose { IslandState.setReplyEditing(false) } }
    run {
        // v68 inline RemoteInput reply: type here, Send
        // fires the action PendingIntent with the reply
        // attached — the messaging app never opens.
        Row(Modifier.fillMaxWidth().padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement =
                Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = replyText,
                onValueChange = { replyText = it },
                placeholder = { Text(tr("Type a reply"),
                    color = theme.onIsland.copy(alpha = .5f),
                    fontSize = 13.sp) },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = theme.onIsland, fontSize = 14.sp),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Send),
                keyboardActions =
                    androidx.compose.foundation.text
                        .KeyboardActions(onSend = {
                            if (replyText.isNotBlank() &&
                                IslandState.performAction(
                                    cardContext, ev, action,
                                    replyText.trim())) {
                                onSent()
                                IslandState.dismiss(ev)
                            }
                        }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = theme.accent,
                    unfocusedBorderColor =
                        theme.onIsland.copy(alpha = .35f),
                    cursorColor = theme.accent),
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1f)
                    .focusRequester(replyFocus))
            Surface(shape = RoundedCornerShape(50),
                color = theme.accent,
                modifier = Modifier.clickable {
                    if (replyText.isNotBlank()) {
                        Haptics.toggle()
                        if (IslandState.performAction(
                                cardContext, ev, action,
                                replyText.trim())) {
                            onSent()
                            IslandState.dismiss(ev)
                        }
                    }
                }.a11yMergedButton(tr("Send")) {
                    if (replyText.isNotBlank()) {
                        Haptics.toggle()
                        if (IslandState.performAction(
                                cardContext, ev, action,
                                replyText.trim())) {
                            onSent()
                            IslandState.dismiss(ev)
                        }
                    }
                }) {
                Text(tr("Send"), color = theme.onAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(
                        horizontal = 14.dp, vertical = 10.dp))
            }
        }
    }
}

val clockStyleOptions = listOf(
    "classic" to "Classic thin", "bold" to "Bold",
    "rounded" to "Rounded", "mono" to "Mono",
    "analogue" to "Analogue mini", "minimal" to "Minimal")

/** v23 clock style picker with live previews (Settings + wizard). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClockStylePicker(prefs: Prefs) {
    val theme = LocalDuoTheme.current
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    Text(tr("Clock style"), color = theme.onSheet, fontSize = 16.sp)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 8.dp)) {
        clockStyleOptions.forEach { (id, label) ->
            val selected = prefs.clockStyle == id
            Surface(shape = RoundedCornerShape(18.dp),
                color = if (selected) theme.chipSelectedBg else theme.chipBg,
                modifier = Modifier.border(
                    if (selected) 2.dp else 1.dp,
                    if (selected) theme.accent else theme.border,
                    RoundedCornerShape(18.dp))
                    .clickable { prefs.updateClockStyle(id) }
                    .a11ySelectable(tr(label), selected) {
                        prefs.updateClockStyle(id) }) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    ClockStylePreview(id, time,
                        if (selected) theme.chipSelectedFg else theme.onSheet)
                    Text(tr(label), fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (selected) theme.chipSelectedFg
                            else theme.onSheet.copy(alpha = .75f),
                        modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

@Composable
fun ClockStylePreview(style: String, time: String, color: Color) {
    when (style) {
        "bold" -> Text(time, color = color, fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold, maxLines = 1)
        "rounded" -> Text(time, color = color, fontSize = 26.sp,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold, maxLines = 1)
        "mono" -> Text(time, color = color, fontSize = 24.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium, maxLines = 1)
        "analogue" -> AnalogueClockFace(34.dp, color)
        "minimal" -> Text(time, color = color, fontSize = 20.sp,
            fontWeight = FontWeight.Light, maxLines = 1)
        else -> Text(time, color = color, fontSize = 26.sp,
            fontWeight = FontWeight.Light, maxLines = 1)
    }
}

@Composable
fun AnalogueClockFace(size: androidx.compose.ui.unit.Dp, color: Color) {
    val cal = java.util.Calendar.getInstance()
    val hour = cal.get(java.util.Calendar.HOUR) +
        cal.get(java.util.Calendar.MINUTE) / 60f
    val minute = cal.get(java.util.Calendar.MINUTE) +
        cal.get(java.util.Calendar.SECOND) / 60f
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(color.copy(alpha = .16f), r, c)
        drawCircle(color, r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(2.5f))
        fun hand(angleDeg: Float, len: Float, width: Float, col: Color) {
            val a = Math.toRadians((angleDeg - 90).toDouble())
            drawLine(col, c, Offset(c.x + (kotlin.math.cos(a) * len).toFloat(),
                c.y + (kotlin.math.sin(a) * len).toFloat()), width,
                cap = StrokeCap.Round)
        }
        hand(hour * 30f, r * 0.52f, 5f, color)
        hand(minute * 6f, r * 0.78f, 3.5f, color)
        drawCircle(color, 3.5f, c)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClockWidget(prefs: Prefs? = null, scale: Float = 1f, onLongPress: () -> Unit = {}) {
    val clockContext = LocalContext.current
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { now = Date()
        delay(60_000L - (System.currentTimeMillis() % 60_000L) + 50L) } }
    val time = SimpleDateFormat(
        if (android.text.format.DateFormat.is24HourFormat(clockContext))
            "HH:mm" else "h:mm", Locale.getDefault()).format(now)
    val date = SimpleDateFormat("EEEE d MMMM", I18nState.locale()).format(now)
    // v218 (S6, Barney): the DATE portion is its
    // own tap target — it opens the calendar app
    // at the current date (openCalendarAtDate;
    // inert when no calendar app answers). Until
    // now the whole block was one tap target and
    // a date tap opened the CLOCK app like any
    // other part. The time portion and the rest
    // of the block keep the container's behaviour
    // (tap = clock app, long-press = settings);
    // the date's own target also carries the
    // long-press, so settings stay reachable
    // from the whole block. Settings/wizard
    // previews (prefs == null) stay decorative.
    val dateTap = if (prefs == null) Modifier
        else Modifier.combinedClickable(
            onClick = {
                openCalendarAtDate(clockContext,
                    System.currentTimeMillis()) },
            onClickLabel = tr("Open calendar app"),
            onLongClickLabel = tr("Clock settings"),
            onLongClick = {
                if (!InteractionGuard
                        .longPressSuppressed()) {
                    Haptics.pickup(); onLongPress() } })
    val style = prefs?.clockStyle ?: "classic"
    val theme = LocalDuoTheme.current
    // v16 compact clock block; v17 long-press -> clock settings;
    // v23 styles: classic thin / bold / rounded / mono / analogue
    // mini / minimal (Settings + wizard, live preview).
    // v24: same side padding as the icon grid (icon tile inset
    // within its cell), so clock and icons share a left edge.
    Column(Modifier.fillMaxWidth()
        .padding(start = (3 * scale).dp, end = (3 * scale).dp)
        // v136: clock as one labelled button on home
        // (extras below keep their own nodes); settings/
        // wizard previews are decorative.
        .then(if (prefs == null) Modifier.a11yClear()
            else Modifier.a11yButton(
                label = a11yJoinDescription(
                    listOf(tr("Clock"), time, date)),
                onClickLabel = tr("Open clock app"),
                onLongClickLabel = tr("Clock settings"),
                customActions = listOf(
                    tr("Clock settings") to {
                        onLongPress(); Unit }),
                onLongClick = {
                    if (!InteractionGuard
                            .longPressSuppressed()) {
                        Haptics.pickup(); onLongPress() } }) {
                openClockApp(clockContext) })
        .combinedClickable(
        // v45 (Barney): tap opens the clock app (home
        // clock only, not Settings/wizard previews);
        // long-press still opens clock settings.
        onClick = { if (prefs != null) openClockApp(clockContext) },
        onClickLabel = tr("Open clock app"),
        onLongClickLabel = tr("Clock settings"),
        onLongClick = {
            // v55: not during/just after a page swipe.
            if (!InteractionGuard.longPressSuppressed()) {
                Haptics.pickup(); onLongPress() } })) {
        when (style) {
            "analogue" -> Row(verticalAlignment = Alignment.CenterVertically) {
                AnalogueClockFace((58 * scale).dp, theme.homeText)
                Spacer(Modifier.width((14 * scale).dp))
                Column {
                    Text(time, color = theme.homeText,
                        fontSize = (34 * scale).sp, lineHeight = (38 * scale).sp,
                        fontWeight = FontWeight.Light, maxLines = 1)
                    Text(date, color = theme.homeDim,
                        fontSize = (15 * scale).sp, lineHeight = (20 * scale).sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.then(dateTap))
                }
            }
            "minimal" -> Text(time, color = theme.homeText,
                fontSize = (40 * scale).sp, lineHeight = (46 * scale).sp,
                fontWeight = FontWeight.Light, maxLines = 1)
            else -> {
                Text(time, color = theme.homeText,
                    fontSize = (54 * scale).sp, lineHeight = (60 * scale).sp,
                    fontFamily = when (style) {
                        "mono" -> FontFamily.Monospace
                        "rounded" -> FontFamily.SansSerif
                        else -> FontFamily.Default },
                    fontWeight = when (style) {
                        "bold" -> FontWeight.ExtraBold
                        "rounded" -> FontWeight.SemiBold
                        "mono" -> FontWeight.Medium
                        else -> FontWeight.Light },
                    maxLines = 1)
                Text(date, color = theme.homeDim,
                    fontSize = (16 * scale).sp, lineHeight = (21 * scale).sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.then(dateTap))
            }
        }
        if (prefs != null) ClockExtras(prefs, scale)
    }
}


/** v15.1 notification dots. Style from LocalNotificationDotStyle:
 *  off / red dot / red pill with count / dot in the app icon's
 *  dominant colour. Counts live in NotificationDots (island listener).
 *  Drawn top-end of the icon; never hit-testable (plain Box/Text, no
 *  clickable), so it cannot block the icon's own gestures. */
private val dominantColourCache =
    java.util.concurrent.ConcurrentHashMap<String, Color>()

/** Dominant saturated colour of an icon bitmap, cached per package.
 *  Samples a 24x24 grid, ignores transparent/grey/near-black/white
 *  pixels, buckets by hue weighted by saturation, averages the
 *  winning bucket. Falls back to notification red. */
fun dominantIconColour(cacheKey: String, icon: ImageBitmap?): Color {
    dominantColourCache[cacheKey]?.let { return it }
    val fallback = Color(0xFFFF3B30)
    if (icon == null) return fallback
    val colour = try {
        val bmp = icon.asAndroidBitmap()
        val stepX = (bmp.width / 24).coerceAtLeast(1)
        val stepY = (bmp.height / 24).coerceAtLeast(1)
        val buckets = Array(12) { DoubleArray(4) } // weight, r, g, b sums
        val hsv = FloatArray(3)
        var y = stepY / 2
        while (y < bmp.height) {
            var x = stepX / 2
            while (x < bmp.width) {
                val px = bmp.getPixel(x, y)
                if (android.graphics.Color.alpha(px) >= 128) {
                    android.graphics.Color.colorToHSV(px, hsv)
                    val sat = hsv[1]; val value = hsv[2]
                    if (sat >= 0.28f && value in 0.10f..0.98f) {
                        val b = buckets[((hsv[0] / 30f).toInt()).coerceIn(0, 11)]
                        val w = sat.toDouble()
                        b[0] += w
                        b[1] += android.graphics.Color.red(px) * w
                        b[2] += android.graphics.Color.green(px) * w
                        b[3] += android.graphics.Color.blue(px) * w
                    }
                }
                x += stepX
            }
            y += stepY
        }
        val best = buckets.maxByOrNull { it[0] }
        if (best == null || best[0] <= 0.0) fallback
        else Color(
            (best[1] / best[0] / 255.0).toFloat().coerceIn(0f, 1f),
            (best[2] / best[0] / 255.0).toFloat().coerceIn(0f, 1f),
            (best[3] / best[0] / 255.0).toFloat().coerceIn(0f, 1f))
    } catch (e: Exception) { fallback }
    dominantColourCache[cacheKey] = colour
    return colour
}

@Composable
fun BoxScope.NotificationDot(count: Int, iconSize: Float,
                             colourIcon: ImageBitmap? = null,
                             colourKey: String = "") {
    val style = LocalNotificationDotStyle.current
    if (count <= 0 || style == "off") return
    val theme = LocalDuoTheme.current
    val bg = when (style) {
        "colour" -> remember(colourKey, colourIcon) {
            dominantIconColour(colourKey, colourIcon) }
        // v54 (Barney): Material You dot, from the chosen palette.
        "materialyou" -> theme.materialYouDot
        else -> Color(0xFFFF3B30)
    }
    if (style == "number") {
        val h = (iconSize * 0.34f).coerceIn(16f, 22f)
        Box(Modifier.align(Alignment.TopEnd)
            .offset(x = (h * 0.32f).dp, y = (-h * 0.30f).dp)
            .height(h.dp).widthIn(min = h.dp)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.5.dp, theme.sheetSolid, RoundedCornerShape(50))
            .a11yClear()
            .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center) {
            // v57 (Barney screenshot): the number sat high in
            // the badge — default font padding/line box. Pin
            // lineHeight to the font size and drop font
            // padding so the glyph centres optically.
            Text(if (count > 99) "99+" else count.toString(),
                color = if (bg.luminance() > 0.55f) Color.Black else Color.White,
                fontSize = (h * 0.58f).sp, lineHeight = (h * 0.58f).sp,
                fontWeight = FontWeight.Bold, maxLines = 1,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                style = TextStyle(platformStyle = PlatformTextStyle(
                    includeFontPadding = false)))
        }
    } else {
        val d = (iconSize * 0.26f).coerceIn(10f, 16f)
        Box(Modifier.align(Alignment.TopEnd)
            .offset(x = (d * 0.30f).dp, y = (-d * 0.30f).dp)
            .size(d.dp).clip(CircleShape).background(bg)
            .border(1.5.dp, theme.sheetSolid, CircleShape))
    }
}


/** v54 page-edit remove badge (apps + folders): drawn minus glyph
 *  centred geometrically in its circle — the old Text "−" sat
 *  off-centre (font line box/baseline). 28dp touch target around
 *  the same 22dp circle, centred on the icon's top-start corner
 *  overlap exactly as before. */
@Composable
fun BoxScope.RemoveBadge(onRemove: () -> Unit) {
    val theme = LocalDuoTheme.current
    Box(Modifier.align(Alignment.TopStart)
            .offset(x = (-8).dp, y = (-8).dp)
            .size(28.dp)
            .clickable { onRemove() }
            .a11yMergedButton(tr("Remove")) { onRemove() },
        contentAlignment = Alignment.Center) {
        Surface(shape = CircleShape, color = theme.sheetSolid,
            shadowElevation = 4.dp,
            modifier = Modifier.size(22.dp)
                .border(1.dp, theme.border, CircleShape)) {
            Box(contentAlignment = Alignment.Center) {
                DuoGlyph("minus", theme.onSheet, 13.dp)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIcon(app: AppEntry, showLabel: Boolean, onLongPress: (AppEntry) -> Unit, iconSize: Float = 56f,
            labelSp: Float? = null, labelWidthDp: Float? = null,
            editMode: Boolean = false, onRemove: (() -> Unit)? = null, jiggleSeed: Int = 0,
            dragManaged: Boolean = false, suggested: Boolean = false,
            // v202 Item T: a host that owns the
            // icon's tap (the minimised capsule's
            // For now pill — tapping it EXPANDS
            // the capsule, never launches) can
            // override the activation. Null (every
            // existing caller) = tap launches.
            onTapOverride: (() -> Unit)? = null,
            onIconDragStart: () -> Unit = {}, onIconDrag: (Offset) -> Unit = {},
            onIconDragEnd: () -> Unit = {}, onIconDragCancel: () -> Unit = {},
            // v136: TalkBack custom actions (edit/move) from
            // the surface that owns this icon; a11yEnabled
            // false where an overlay owns the node instead
            // (taskbar) so there is exactly one stop.
            a11yActions: List<A11yAction> = emptyList(),
            a11yEnabled: Boolean = true) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    // v11 iOS-style edit mode: subtle jiggle (phase-offset per icon so the
    // grid does not move in lockstep) + remove badge. Tap in edit mode
    // opens the app menu instead of launching.
    // v14 perf: the infinite jiggle transition used to be created for
    // EVERY icon all the time (dozens of running animations on the home
    // screen + library = sluggish). It now exists only in edit mode.
    // v15 perf: no per-icon infinite jiggle transition (dozens of running
    // animations recomposing the whole grid every frame). Edit mode uses
    // a static alternating tilt instead — same affordance, zero cost.
    // v17: real animated jiggle again, but ONLY composed in edit mode
    // (Barney asked for animated icons there); phase-offset per icon.
    val animationsOff = rememberAnimationsOff()
    val angle = if (!editMode || animationsOff) 0f else {
        val transition = rememberInfiniteTransition(label = "jiggle")
        val a by transition.animateFloat(-1.15f, 1.15f,
            infiniteRepeatable(tween(160, easing = LinearEasing),
                RepeatMode.Reverse,
                StartOffset((jiggleSeed % 6) * 40)), label = "jiggleAngle")
        a
    }
    // v12 drag fix: in v11 the icon's combinedClickable long-press opened
    // the popup menu on EVERY long press, so the parent drag detector
    // never got a chance — drag-and-drop simply never started. Drag-
    // managed icons (pinned + dock) now own both detectors here: tap
    // launches (or opens the menu in edit mode), long-press picks the
    // icon up, moving drags it, and the caller decides on release
    // (no movement = menu, movement = drop).
    // v14 app-open animation: press squash + icon window bounds for the
    // scale-up launch transition. Bounds captured in layout (free);
    // press state only animates while a finger is down.
    val hostView = LocalView.current
    var iconBounds by remember { mutableStateOf<android.graphics.Rect?>(null) }
    var iconPressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(if (iconPressed) 0.86f else 1f,
        tween(90), label = "iconPress")
    fun launchFromIcon() = launchApp(context, app, hostView, iconBounds)
    // v202 Item T: the ONE activation decision —
    // edit mode opens the menu, a host override
    // runs, otherwise the tap launches. Every
    // tap path (drag-managed detector, plain
    // combinedClickable, TalkBack button) routes
    // through here so an override can never be
    // honoured by one path and ignored by
    // another.
    val tapOverrideState =
        rememberUpdatedState(onTapOverride)
    fun activateIcon() {
        val override = tapOverrideState.value
        if (editMode) onLongPress(app)
        else if (override != null) override()
        else launchFromIcon() }
    val dragStartState = rememberUpdatedState(onIconDragStart)
    val dragState = rememberUpdatedState(onIconDrag)
    val dragEndState = rememberUpdatedState(onIconDragEnd)
    val dragCancelState = rememberUpdatedState(onIconDragCancel)
    // v20 longer-press menu while held is timed CENTRALLY in
    // IconDragGhost (see there for the v16-v19 root cause: cumulative
    // finger-jitter distance blew the stillness budget, so the menu
    // only ever appeared on release). Tap suppression after that
    // menu fires reads IconDragGhost.menuFiredAt.
    val tapModifier = if (dragManaged) Modifier
        .pointerInput(app.packageName, app.className, editMode) {
            detectTapGestures(
                onPress = { iconPressed = true; tryAwaitRelease(); iconPressed = false },
                onTap = {
                    if (System.currentTimeMillis() - IconDragGhost.menuFiredAt < 1500L) Unit
                    else activateIcon() })
        }
        .pointerInput(app.packageName, app.className, "drag") {
            detectDragGesturesAfterLongPress(
                onDragStart = {
                    // v55: page content travels with the finger
                    // during a swipe, so this can fire mid-swipe
                    // with a locally stationary touch — suppress.
                    if (!InteractionGuard.longPressSuppressed()) {
                        InteractionGuard.appLongPressAt =
                            System.currentTimeMillis()
                        dragStartState.value() }
                },
                onDragEnd = { dragEndState.value() },
                onDragCancel = { dragCancelState.value() },
                onDrag = { change, amount -> change.consume()
                    dragState.value(amount) })
        }
    else Modifier.combinedClickable(
        onClick = { activateIcon() },
        onClickLabel = if (editMode) tr("App options")
            else tr("Open") + " " + app.label,
        onLongClickLabel = tr("App options"),
        onLongClick = { InteractionGuard.appLongPressAt = System.currentTimeMillis(); onLongPress(app) })
    Column(horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = (iconSize * 0.05f).dp)
            .onGloballyPositioned { c ->
                val b = c.boundsInWindow()
                iconBounds = android.graphics.Rect(b.left.toInt(), b.top.toInt(),
                    b.right.toInt(), b.bottom.toInt())
            }
            .graphicsLayer {
                rotationZ = angle
                scaleX = pressScale; scaleY = pressScale
            }
            // v136: one labelled button node. Drag-managed
            // icons had NO semantics click (tap detector
            // only), so TalkBack could not open them at
            // all; double-tap now launches (edit mode:
            // app options, same as tap), long-press /
            // custom action opens app options (Move to
            // category, pin, hide, lock live there).
            .then(if (!a11yEnabled) Modifier.a11yClear()
                else Modifier.a11yButton(
                    label = app.label,
                    stateDescription = a11yJoinDescription(
                        listOf(
                            if (suggested) tr("For now")
                                else null,
                            (NotificationDots.counts.value[
                                app.packageName] ?: 0)
                                .takeIf { it > 0 }?.let {
                                    a11yCountDescription(it,
                                        tr("notification"),
                                        tr("notifications")) },
                            if (editMode) tr("Editing")
                                else null)),
                    onClickLabel = if (editMode)
                        tr("App options")
                        else tr("Open") + " " + app.label,
                    onLongClickLabel = tr("App options"),
                    customActions = a11yActions,
                    onLongClick = { onLongPress(app) }) {
                    activateIcon() })
            .then(tapModifier)) {
        Box {
            Box(Modifier.size(iconSize.dp).clip(currentIconShape()).background(theme.iconBg)
                // v24 suggested (smart-fill) dock icon: slight
                // purple frame like the Suggested category ring.
                .then(if (suggested) Modifier.border(1.5.dp,
                    BookAiPurple.copy(alpha = .9f),
                    currentIconShape())
                    else Modifier),
                contentAlignment = Alignment.Center) {
                val shownIcon = displayIconOf(app)
                if (shownIcon != null) Image(shownIcon, contentDescription = null,
                    Modifier.size((iconSize *
                        iconImageSizeFraction(
                            LocalIconShape.current)).dp)
                        // v115: clip the bitmap itself,
                        // like search — legacy square
                        // artwork (Work) must not show
                        // square corners in the tile.
                        .clip(currentIconShape()))
                else Text(app.label.take(1), color = theme.homeText, fontSize = (iconSize * 0.4f).sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.a11yClear())
            }
            if (editMode && onRemove != null) RemoveBadge(onRemove)
            // v15.1 notification dot (dock / page / library / search /
            // folder members all render through AppIcon).
            // v23 Pixel-style suggested marker: small accent
            // sparkle badge, top-start (dots own top-end).
            if (suggested) Box(Modifier.align(Alignment.TopStart)
                .offset(x = (-3).dp, y = (-3).dp).size(16.dp)
                .clip(CircleShape).background(BookAiPurple)
                .border(1.5.dp, theme.sheetSolid, CircleShape),
                contentAlignment = Alignment.Center) {
                DuoGlyph("sparkle", Color.White, 10.dp) }
            if (AppLockGate.lockedVersion >= 0 &&
                AppLockGate.isLocked(context, app))
                LockBadge(iconSize)
            if (app.packageName != "folder") NotificationDot(
                count = NotificationDots.counts.value[app.packageName] ?: 0,
                iconSize = iconSize, colourIcon = displayIconOf(app),
                colourKey = app.packageName)
        }
        if (showLabel) {
            // v18 label fit: icon 0.88 + label must fit the 1.18 cell;
            // v16 label fix (root cause of chopped names in Library
            // and on pages): v15 put .height(fs*1.18) BEFORE
            // .padding(top=...), so the padding was carved out of the
            // reserved line box and descenders (g, y, p) were clipped.
            // Padding now comes first and the line box is taller.
            val fs = labelSp ?: iconSize * 0.20f
            // v70: labels inside Library/search tiles sit on
            // element surfaces, not the wallpaper — tileText
            // keeps contrast whatever the tint does.
            Text(app.label, color = when (
                    LocalIconSurface.current) {
                    "home" -> theme.homeText
                    "library" -> theme.libraryLabelColor
                    else -> theme.tileText },
                fontSize = fs.sp,
                lineHeight = (fs * 1.28f).sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                modifier = Modifier.width((labelWidthDp ?: iconSize * 1.42f).dp)
                    .padding(top = (iconSize * 0.035f).dp)
                    .a11yClear())
        }
    }
}


/** v15 folders: open-folder state (root-level, like the drag ghost, so
 *  page and dock folders open the same expanding grid). */
object FolderUi {
    var openId by mutableStateOf<String?>(null)
}

/** Folder tile: 2x2 mini icons in a tile, like an App Library category.
 *  Tap opens, long-press picks up to drag (release without moving =
 *  folder menu via onLongPress), edit-mode badge removes the folder. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderIcon(folder: AppFolder, apps: List<AppEntry>, showLabel: Boolean,
               iconSize: Float = 56f, editMode: Boolean = false,
               labelSp: Float? = null, labelWidthDp: Float? = null,
               onRemove: (() -> Unit)? = null,
               onLongPress: (AppEntry) -> Unit = {},
               entry: AppEntry,
               onIconDragStart: () -> Unit = {}, onIconDrag: (Offset) -> Unit = {},
               onIconDragEnd: () -> Unit = {}, onIconDragCancel: () -> Unit = {},
               a11yActions: List<A11yAction> = emptyList(),
               a11yEnabled: Boolean = true) {
    val theme = LocalDuoTheme.current
    val byKey = remember(apps) { apps.associateBy { appKey(it) } }
    val members = folder.keys.mapNotNull { byKey[it] }
    val dragStartState = rememberUpdatedState(onIconDragStart)
    val dragState = rememberUpdatedState(onIconDrag)
    val dragEndState = rememberUpdatedState(onIconDragEnd)
    val dragCancelState = rememberUpdatedState(onIconDragCancel)
    // v20 longer-press menu: central timer in IconDragGhost.
    Column(horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = (iconSize * 0.05f).dp)
            // v136: labelled folder button (tap detector
            // had no semantics click); state = member and
            // notification counts.
            .then(if (!a11yEnabled) Modifier.a11yClear()
                else Modifier.a11yButton(
                    label = tr(folder.name),
                    stateDescription = a11yJoinDescription(
                        listOf(tr("Folder"),
                            a11yCountDescription(members.size,
                                tr("app"), tr("apps")),
                            members.sumOf {
                                NotificationDots.counts.value[
                                    it.packageName] ?: 0 }
                                .takeIf { it > 0 }?.let {
                                    a11yCountDescription(it,
                                        tr("notification"),
                                        tr("notifications")) },
                            if (editMode) tr("Editing")
                                else null)),
                    onClickLabel = if (editMode)
                        tr("Folder options")
                        else tr("Open folder"),
                    onLongClickLabel = tr("Folder options"),
                    customActions = a11yActions,
                    onLongClick = { onLongPress(entry) }) {
                    if (editMode) onLongPress(entry)
                    else { Haptics.folderOpen()
                        FolderUi.openId = folder.id } })
            .pointerInput(folder.id, editMode) {
                detectTapGestures(onTap = {
                    if (System.currentTimeMillis() - IconDragGhost.menuFiredAt < 1500L) Unit
                    else if (editMode) onLongPress(entry)
                    else { Haptics.folderOpen(); FolderUi.openId = folder.id } })
            }
            .pointerInput(folder.id, "folderdrag") {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        if (!InteractionGuard.longPressSuppressed()) {
                            InteractionGuard.appLongPressAt =
                                System.currentTimeMillis()
                            dragStartState.value() }
                    },
                    onDragEnd = { dragEndState.value() },
                    onDragCancel = { dragCancelState.value() },
                    onDrag = { change, amount -> change.consume()
                        dragState.value(amount) })
            }) {
        Box {
            // v24: folder frame matched to a normal icon tile
            // (was reading taller/heavier: full-size bordered
            // tile + wider column padding than AppIcon).
            Box(Modifier.size((iconSize * 0.94f).dp)
                .aspectRatio(1f)
                .clip(currentIconShape())
                .background(theme.tileBg)
                .border(1.dp, theme.border, currentIconShape())
                .padding((iconSize * 0.08f).dp)) {
                if (members.size <= 2) {
                    // v23: 1-2 members = one CENTRED row of square
                    // cells. v22's 2x2 left the bottom half empty,
                    // so the whole tile read as elongated vertically
                    // (Barney's screenshot).
                    val cell = (iconSize * 0.78f - 3f) / 2f
                    Row(Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(
                            3.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically) {
                        members.forEach { app ->
                            Box(Modifier.size(cell.dp)
                                .clip(currentIconShape())
                                .background(theme.tileCellBg),
                                contentAlignment = Alignment.Center) {
                                val miniIcon = displayIconOf(app)
                                if (miniIcon != null) Image(miniIcon, null,
                                    Modifier.fillMaxSize().padding(
                                        if (LocalIconShape.current ==
                                            "squircle") 1.dp else 0.dp)
                                        .clip(currentIconShape()))
                                else Text(app.label.take(1), color = theme.homeText,
                                    fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.a11yClear())
                            }
                        }
                        if (members.isEmpty())
                            DuoGlyph("folder", theme.homeDim, 22.dp)
                    }
                } else Column(Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    val slots = members.take(4) +
                        List((4 - members.size).coerceAtLeast(0)) { null }
                    slots.chunked(2).forEach { rowApps ->
                        Row(Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            rowApps.forEach { app ->
                                if (app == null) {
                                    Spacer(Modifier.weight(1f).fillMaxHeight())
                                } else
                                Box(Modifier.weight(1f).fillMaxHeight()
                                    .clip(currentIconShape())
                                    .background(theme.tileCellBg),
                                    contentAlignment = Alignment.Center) {
                                    val miniIcon = displayIconOf(app)
                                    if (miniIcon != null) Image(miniIcon, null,
                                        Modifier.fillMaxSize().padding(
                                        if (LocalIconShape.current ==
                                            "squircle") 1.dp else 0.dp)
                                        .clip(currentIconShape()))
                                    else Text(app.label.take(1), color = theme.homeText,
                                        fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                        modifier = Modifier.a11yClear())
                                }
                            }
                        }
                    }
                }
            }
            if (editMode && onRemove != null) RemoveBadge(onRemove)
            // v15.1 folder dot: total of members' notification counts;
            // colour style takes the busiest member's icon colour.
            val dotCounts = NotificationDots.counts.value
            val folderCount = members.sumOf { dotCounts[it.packageName] ?: 0 }
            val busiest = members.maxByOrNull { dotCounts[it.packageName] ?: 0 }
            NotificationDot(count = folderCount, iconSize = iconSize,
                colourIcon = busiest?.icon,
                colourKey = busiest?.packageName ?: folder.id)
        }
        if (showLabel) {
            val fs = labelSp ?: iconSize * 0.20f
            Text(tr(folder.name), color = when (
                    LocalIconSurface.current) {
                    "home" -> theme.homeText
                    "library" -> theme.libraryLabelColor
                    else -> theme.tileText },
                fontSize = fs.sp,
                lineHeight = (fs * 1.28f).sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                modifier = Modifier.width((labelWidthDp ?: iconSize * 1.42f).dp)
                    .padding(top = (iconSize * 0.035f).dp)
                    .a11yClear())
        }
    }
}

/** Open folder: expanding grid like an App Library category, rename at
 *  the top, remove-from-folder badges, dissolve. Tap app launches. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderOverlay(prefs: Prefs, apps: List<AppEntry>, currentUserPage: Int,
                  sideDock: Boolean = true, dockRight: Boolean = true,
                  inner: Boolean = true,
                  onLongPressApp: (AppEntry) -> Unit) {
    // v19 (Barney): an opened folder has NO background/card at all. It
    // replaces the page beside the dock, exactly mimicking an opened
    // App Library category: title, "< Back", plain icon grid over the
    // wallpaper. HomeScreen hides the page underneath while open.
    val folderId = FolderUi.openId ?: return
    val folder = prefs.folderById(folderId)
    if (folder == null) { FolderUi.openId = null; return }
    val theme = LocalDuoTheme.current
    val context = LocalContext.current
    val byKey = remember(apps) { apps.associateBy { appKey(it) } }
    val members = folder.keys.mapNotNull { byKey[it] }
    var name by remember(folder.id) { mutableStateOf(folder.name) }
    var editingName by remember(folder.id) { mutableStateOf(false) }
    val openAnim = remember(folder.id) { Animatable(0f) }
    LaunchedEffect(folder.id) { openAnim.animateTo(1f, tween(260)) }
    BackHandler { FolderUi.openId = null }
    BoxWithConstraints(Modifier.fillMaxSize().zIndex(40f)
        .statusBarsPadding()
        .padding(start = (if (inner) 16.dp else 26.dp) +
                (if (sideDock && !dockRight) 92.dp else 0.dp),
            end = (if (inner) 16.dp else 26.dp) +
                (if (sideDock && dockRight) 92.dp else 0.dp),
            top = 16.dp, bottom = if (sideDock) 8.dp else 118.dp)) {
        // v71 (Dávid): same side-dock squash as the
        // Library category grid — columns/icon/label from
        // the actual width, never a fixed 62dp icon in a
        // ~43dp cell.
        val folderLayout = appGridLayout(maxWidth.value,
            (maxWidth.value / 96).toInt().coerceIn(4, 9))
        val gridColumns = folderLayout.columns
        Column(Modifier.fillMaxSize().graphicsLayer {
            val t = openAnim.value
            scaleX = 0.94f + 0.06f * t; scaleY = 0.94f + 0.06f * t
            alpha = t
            transformOrigin = TransformOrigin(0.5f, 0.35f)
        }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (editingName) OutlinedTextField(value = name,
                    onValueChange = { name = it; prefs.renameFolder(folder.id, it) },
                    singleLine = true, label = { Text(tr("Folder name")) },
                    shape = RoundedCornerShape(16.dp),
                    keyboardActions = KeyboardActions(onDone = { editingName = false }),
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = theme.homeText,
                        unfocusedTextColor = theme.homeText,
                        cursorColor = theme.homeText,
                        focusedBorderColor = theme.accent,
                        unfocusedBorderColor = theme.homeText.copy(alpha = .35f),
                        focusedContainerColor = theme.onSheet.copy(alpha = .08f),
                        unfocusedContainerColor = theme.onSheet.copy(alpha = .08f)))
                else Text(name, color = theme.homeText,
                    fontSize = if (inner) 24.sp else 20.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                        .combinedClickable(onClick = {},
                            onLongClick = { Haptics.pickup(); editingName = true })
                        .a11yButton(label = name,
                            stateDescription = tr("Folder"),
                            onClickLabel = tr("Rename folder"),
                            onLongClickLabel = tr("Rename folder"),
                            onLongClick = {
                                Haptics.pickup()
                                editingName = true }) {
                            Haptics.pickup(); editingName = true }
                        .padding(bottom = 12.dp))
            }
            TextButton(onClick = { FolderUi.openId = null }) {
                Text(tr("\u2039 Back"), color = theme.homeText) }
            if (members.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center) {
                Text(tr("Empty folder"),
                    color = theme.homeDim, fontSize = 14.sp)
            } else {
                val folderGridState = rememberLibraryGridState()
                LazyVerticalGrid(columns = GridCells.Fixed(gridColumns),
                state = folderGridState,
                modifier = Modifier.weight(1f)
                    .verticalScrollEdgeFade(folderGridState),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(members, key = { appKey(it) }) { app ->
                    var rootCenter by remember(appKey(app)) { mutableStateOf(Offset.Zero) }
                    var dragOffset by remember(appKey(app)) { mutableStateOf(Offset.Zero) }
                    Box(Modifier.onGloballyPositioned { coords ->
                            rootCenter = coords.positionInRoot() +
                                Offset(coords.size.width / 2f, coords.size.height / 2f)
                        }, contentAlignment = Alignment.Center) {
                        AppIcon(app, true, onLongPress = { a ->
                            FolderUi.openId = null; onLongPressApp(a) },
                            iconSize = folderLayout.iconDp,
                            labelWidthDp = folderLayout.labelDp,
                            dragManaged = true,
                            onIconDragStart = {
                                dragOffset = Offset.Zero
                                IconDragGhost.begin(app, DragSource.Library, -1,
                                    rootCenter, folderLayout.iconDp,
                                    onMenu = {
                                        FolderUi.openId = null
                                        onLongPressApp(app) },
                                    onPlaced = {
                                        prefs.removeFromFolder(folder.id, appKey(app))
                                        Toast.makeText(context,
                                            app.label + " " + tr("removed from folder"),
                                            Toast.LENGTH_SHORT).show()
                                    },
                                    // v21: dropped back onto its own
                                    // folder = stays in it (the drop
                                    // resolver returns KeptInFolder and
                                    // onPlaced never fires); a cancelled
                                    // drop reopens the folder so the
                                    // app never looks vanished.
                                    originFolderId = folder.id,
                                    onCancelled = { FolderUi.openId = folder.id })
                                FolderUi.openId = null
                            },
                            onIconDrag = {
                                dragOffset += it
                                IconDragGhost.move(rootCenter + dragOffset) },
                            onIconDragEnd = { dragOffset = Offset.Zero },
                            onIconDragCancel = { dragOffset = Offset.Zero })
                    }
                }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("${members.size} " + tr("apps"),
                    color = theme.homeDim, fontSize = 12.sp,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    prefs.dissolveFolder(folder.id, currentUserPage)
                    FolderUi.openId = null
                }) { Text(tr("Dissolve folder"), color = theme.link) }
            }
        }
    }
}

@Composable
fun AppGrid(apps: List<AppEntry>, columns: Int, showLabels: Boolean, onLongPress: (AppEntry) -> Unit,
            modifier: Modifier = Modifier, forceFadeBottom: Boolean = false,
            bottomPaddingDp: Int = 64,
            onIconDrop: (AppEntry, DragSource, Int, Offset, Float) -> DropResult =
                { _, _, _, _, _ -> DropResult.Cancelled },
            onDragStart: () -> Unit = {}, onDragMove: (Offset) -> Unit = {},
            resetScrollKey: Any? = null) {
    // v14: long-press drags an icon OUT of the library onto a home page
    // or the dock (root ghost + central drop resolution). No-move
    // long-press still opens the app menu.
    // v129: non-saveable state (see
    // rememberLibraryGridState) — fresh composition
    // starts at index 0 by construction; the v128
    // scrollToItem(0)-on-first-composition raced the
    // saveable restore + async inventory and lost.
    // v62 resetScrollKey behaviour below unchanged
    // (new query / category / Library leave -> top).
    val gridState = rememberLibraryGridState()
    LaunchedEffect(resetScrollKey) {
        if (resetScrollKey != null) gridState.scrollToItem(0) }
    // v71 (Dávid): columns were derived from the Library
    // content width BEFORE its 26dp side padding and
    // clamped to >= 4, with a fixed 62dp icon / 92dp
    // label. Side dock on a slab left ~43dp cells:
    // squashed clipped icons, truncated labels. Bottom
    // dock had full width and looked fine. Geometry now
    // comes from the grid's actual width: drop columns
    // until cells fit, scale icon/label to the cell.
    BoxWithConstraints(modifier) {
    val layout = appGridLayout(maxWidth.value, columns)
    LazyVerticalGrid(columns = GridCells.Fixed(layout.columns),
        state = gridState,
        // v53: fade ramps with distance past each edge;
        // no top fade until scrolled, no bottom fade once
        // the last row is fully in.
        modifier = Modifier.fillMaxSize()
            .verticalScrollEdgeFade(gridState,
            fadeDp = 44f,
            bottomFadeDp = if (forceFadeBottom) 110f else 44f,
            forceBottom = forceFadeBottom),
        // v23: rows were too crowded (Barney screenshot) — real
        // vertical breathing room between icon rows.
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(12.dp, 16.dp, 12.dp, bottomPaddingDp.dp)) {
        items(apps, key = { it.packageName + it.className }, contentType = { "app" }) { app ->
            var rootCenter by remember(app.packageName, app.className) { mutableStateOf(Offset.Zero) }
            var dragOffset by remember(app.packageName, app.className) { mutableStateOf(Offset.Zero) }
            Box(Modifier.onGloballyPositioned { coords ->
                    rootCenter = coords.positionInRoot() +
                        Offset(coords.size.width / 2f, coords.size.height / 2f)
                }, contentAlignment = Alignment.Center) {
                AppIcon(app, showLabels, onLongPress,
                    iconSize = layout.iconDp,
                    labelWidthDp = layout.labelDp, dragManaged = true,
                    onIconDragStart = {
                        dragOffset = Offset.Zero
                        // v15: root session owns the drag from here; if
                        // this item unmounts when the launcher turns
                        // home, the ghost/tracker survive.
                        IconDragGhost.begin(app, DragSource.Library, -1,
                            rootCenter, layout.iconDp,
                            onMenu = { onLongPress(app) })
                        onDragStart()
                    },
                    onIconDrag = {
                        dragOffset += it
                        IconDragGhost.move(rootCenter + dragOffset)
                    },
                    // End/cancel are owned by the root tracker (it sees
                    // the real release); ignoring them here is what
                    // keeps the icon alive across the surface switch.
                    onIconDragEnd = { dragOffset = Offset.Zero },
                    onIconDragCancel = { dragOffset = Offset.Zero })
            }
        }
    }
    }
}

/** v13 dock-drag ghost: drawn at the ROOT of the launcher so the icon
 *  follows the finger everywhere. Inside the dock it was clipped by the
 *  rail/screen edge — Barnabas's screenshot showed it half-cut and then
 *  gone after sliding off the dock. */
object IconDragGhost {
    var app by mutableStateOf<AppEntry?>(null)
    var centerPx by mutableStateOf(Offset.Zero)
    var sizeDp by mutableFloatStateOf(54f)
    var source by mutableStateOf(DragSource.Page)
    var sourcePage by mutableIntStateOf(-1)
    var sourceKey by mutableStateOf<String?>(null)
    var startCenter: Offset = Offset.Zero
    private var beganAt: Long = 0L
    val active: Boolean get() = app != null
    /** v15.1 watchdog: sessions older than 30s are stuck, not drags. */
    fun isStale(): Boolean =
        beganAt > 0L && System.currentTimeMillis() - beganAt > 30_000L
    // Handlers registered by HomeScreen (drop resolution + library
    // drag navigation) and by the drag source (menu / placed hooks).
    var dropHandler: ((AppEntry, DragSource, Int, Offset, Float) -> DropResult)? = null
    var moveHandler: ((Offset) -> Unit)? = null
    private var menuHandler: (() -> Unit)? = null
    private var longerMenuHandler: (() -> Unit)? = null
    private var placedHandler: (() -> Unit)? = null
    private var cancelledHandler: (() -> Unit)? = null
    /** v21: folder the dragged app came out of, if any. Read by the
     *  drop resolver during finish(); reset by every begin(). */
    var originFolderId: String? = null
        private set
    /** When the longer-press menu last fired while held; source tap
     *  detectors suppress the release that follows it. */
    var menuFiredAt: Long = 0L
        private set
    private var sessionId = 0
    private val mainHandler = Handler(Looper.getMainLooper())

    fun begin(app: AppEntry, source: DragSource, sourcePage: Int,
              center: Offset, sizeDp: Float,
              onMenu: () -> Unit = {}, onPlaced: () -> Unit = {},
              onLongerPressMenu: (() -> Unit)? = null,
              originFolderId: String? = null,
              onCancelled: () -> Unit = {}) {
        this.app = app; this.source = source; this.sourcePage = sourcePage
        this.sourceKey = appKey(app); this.centerPx = center
        this.startCenter = center; this.sizeDp = sizeDp
        this.menuHandler = onMenu; this.placedHandler = onPlaced
        this.cancelledHandler = onCancelled
        this.originFolderId = originFolderId
        this.longerMenuHandler = onLongerPressMenu ?: onMenu
        this.beganAt = System.currentTimeMillis()
        Haptics.pickup() // v16 long-press pickup
        InteractionGuard.setIconDragging(true)
        DropZones.updateHover(center)
        // v20 LONGER-PRESS MENU WHILE HELD, timed here at the root.
        // v16-v19 timed it per-icon with a coroutine summing every
        // move event's distance: a "still" finger still emits dozens
        // of 1-2px jitter events, the cumulative path blew the 28px
        // budget within the 380ms window, the menu never fired while
        // held and only appeared on release (DropResult.Menu) —
        // exactly what Barney kept reporting. Net displacement from
        // the pickup point (jitter cancels out) + a main-looper timer
        // that survives the source icon unmounting (Library/folder
        // surfaces) fixes both. Moving to drag (>48px net) cancels it
        // by simply not firing.
        val id = ++sessionId
        mainHandler.postDelayed({
            if (id == sessionId && active &&
                (centerPx - startCenter).getDistance() < 48f) {
                val handler = longerMenuHandler
                menuFiredAt = System.currentTimeMillis()
                InteractionGuard.appLongPressAt = menuFiredAt
                cancelSession()
                Haptics.pickup()
                handler?.invoke()
            }
        }, 800L) // v30: menu triggered too quickly (Barney)
    }
    fun move(center: Offset) {
        if (!active) return
        centerPx = center
        DropZones.updateHover(center)
        moveHandler?.invoke(center)
    }
    /** Finish exactly once, whoever sees the release first (root
     *  tracker in the Initial pass, or the source detector). */
    fun finish() {
        val dragged = app ?: return
        val center = centerPx
        val moved = (center - startCenter).getDistance()
        val src = source; val page = sourcePage
        val menu = menuHandler; val placed = placedHandler
        val cancelled = cancelledHandler
        clear()
        // originFolderId deliberately survives clear() until here:
        // the resolver reads it to spot a drop back onto the folder
        // the app came out of.
        val result = dropHandler?.invoke(dragged, src, page, center, moved)
            ?: DropResult.Cancelled
        originFolderId = null
        when (result) {
            DropResult.Menu -> menu?.invoke()
            DropResult.Placed -> { Haptics.dropSuccess(); placed?.invoke() }
            // v21: back onto its own folder — stays a member, so the
            // folder source's onPlaced (remove-from-folder) must NOT
            // run. That was the disappearing-icon bug.
            DropResult.KeptInFolder -> Haptics.dropSuccess()
            DropResult.Cancelled -> {
                if (moved > 60f) Haptics.error() // v16 rejected drop
                cancelled?.invoke()
            }
        }
    }
    fun cancelSession() { clear() }
    fun clear() {
        sessionId++
        app = null; sourceKey = null; menuHandler = null; placedHandler = null
        cancelledHandler = null; longerMenuHandler = null
        beganAt = 0L
        DropZones.clearHover()
        PushPreviewState.clear()
        InteractionGuard.setIconDragging(false)
    }
}

/**
 * v15 drag tracker: observes every touch at the root in the Initial
 * pass without consuming anything while no drag is active. Once a
 * long-press pickup starts a session, THIS tracker owns the pointer:
 * moves update the ghost (consumed, so pager/pull gestures cannot
 * steal the drag) and the real release resolves the drop — even if
 * the source icon unmounted when the launcher turned from the App
 * Library to the home page under the finger. Source detectors'
 * onDragCancel is therefore ignored while a session is active; only
 * the tracker's own up/cancel ends it.
 */
/**
 * v15.1: drag tracker as a Modifier for the ROOT container.
 *
 * v15 shipped this as a full-screen Box overlay (zIndex 59) sibling of
 * the home screen. A Box with pointerInput is hit-testable, and being
 * topmost it won every hit test: home rendered perfectly and reacted
 * to NOTHING — Barney's "completely freezes" report. Pointer input on
 * an ANCESTOR in the Initial pass observes touches before children
 * without blocking them; it consumes only while a drag session is
 * active, so taps/pager/pull gestures are untouched otherwise.
 */
fun Modifier.dragTrackerInput(): Modifier = this.pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val down = awaitPointerEvent(PointerEventPass.Initial)
                .changes.firstOrNull { it.changedToDown() } ?: continue
            val id = down.id
            val startPos = down.position
            // v56 widget session anchor: the session begins
            // after touch slop, so anchor finger+ghost on the
            // first tracked move instead of the original down.
            var widgetAnchorFinger: Offset? = null
            var widgetAnchorCenter = Offset.Zero
            var widgetAnchorTopLeft = Offset.Zero
            while (true) {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                val ch = ev.changes.firstOrNull { it.id == id } ?: break
                // Watchdog: a session older than 30s is stuck (source
                // unmounted without a release) — drop it and let this
                // touch through normally instead of eating input.
                if (IconDragGhost.active && IconDragGhost.isStale()) {
                    IconDragGhost.cancelSession()
                }
                if (WidgetDragState.active && WidgetDragState.isStale()) {
                    WidgetDragState.cancel()
                }
                if (WidgetDragState.active) {
                    when {
                        ch.changedToUp() -> {
                            ch.consume(); WidgetDragState.finish(); break }
                        !ch.pressed -> {
                            WidgetDragState.cancel(); break }
                        else -> {
                            ch.consume()
                            val anchor = widgetAnchorFinger
                            if (anchor == null) {
                                widgetAnchorFinger = ch.position
                                widgetAnchorCenter =
                                    WidgetDragState.centerPx
                                widgetAnchorTopLeft =
                                    WidgetDragState.topLeftPx
                            } else {
                                val delta = ch.position - anchor
                                WidgetDragState.move(
                                    widgetAnchorCenter + delta,
                                    widgetAnchorTopLeft + delta)
                            }
                        }
                    }
                } else if (IconDragGhost.active) {
                    when {
                        ch.changedToUp() -> { ch.consume(); IconDragGhost.finish(); break }
                        !ch.pressed -> { IconDragGhost.cancelSession(); break }
                        else -> {
                            ch.consume()
                            IconDragGhost.move(IconDragGhost.startCenter +
                                (ch.position - startPos))
                        }
                    }
                } else if (ch.changedToUp() || !ch.pressed) break
            }
        }
    }
}

/** The ghost itself, isolated so centre updates (layout phase) never
 *  recompose the home screen underneath. */
@Composable
fun DragGhostOverlay(prefs: Prefs, apps: List<AppEntry>) {
    val ghost = IconDragGhost.app ?: return
    val theme = LocalDuoTheme.current
    val halfPx = with(LocalDensity.current) {
        (IconDragGhost.sizeDp.dp / 2).roundToPx() }
    Box(Modifier.zIndex(60f)
        .offset { IntOffset(
            IconDragGhost.centerPx.x.toInt() - halfPx,
            IconDragGhost.centerPx.y.toInt() - halfPx) }
        .size(IconDragGhost.sizeDp.dp).scale(1.15f),
        contentAlignment = Alignment.Center) {
        if (ghost.packageName == "folder") {
            val gf = prefs.folderById(ghost.className)
            if (gf != null) FolderIcon(gf, apps, false,
                iconSize = IconDragGhost.sizeDp, entry = ghost)
            else Box(Modifier.size(IconDragGhost.sizeDp.dp))
        } else if (ghost.displayIcon(LocalIconScope.current,
                if (IconDragGhost.source == DragSource.Library)
                    "library" else "home") != null)
            Image(ghost.displayIcon(LocalIconScope.current,
                if (IconDragGhost.source == DragSource.Library)
                    "library" else "home")!!, ghost.label,
            Modifier.size(IconDragGhost.sizeDp.dp)
                .clip(currentIconShape()))
        else Box(Modifier.size(IconDragGhost.sizeDp.dp)
            .clip(currentIconShape())
            .background(theme.iconBg),
            contentAlignment = Alignment.Center) {
            Text(ghost.label.take(1), color = theme.homeText,
                fontWeight = FontWeight.Bold,
                fontSize = (IconDragGhost.sizeDp * 0.4f).sp)
        }
    }
}

/** v56 root widget/clock drag ghost: lives at the root like
 *  the icon ghost, so it stays visible while the page turns
 *  under it (origin page clipped/unmounted). Shows the span
 *  and label; accent = will land, red = blocked. */
@Composable
fun WidgetDragGhostOverlay() {
    if (!WidgetDragState.active) return
    val theme = LocalDuoTheme.current
    val density = LocalDensity.current
    val wDp = with(density) {
        WidgetDragState.ghostWidthPx.toDp() }
    val hDp = with(density) {
        WidgetDragState.ghostHeightPx.toDp() }
    // v103: red means remove-armed (ghost centre in
    // the fixed top pill strip) or genuinely blocked —
    // never an ordinary upward move (the Suggested
    // vanish). The pill is drawn here at the root, in
    // the exact strip that arms it.
    val colour = if (WidgetDragState.removeArmed ||
        !WidgetDragState.valid) Color(0xFFE5484D)
        else theme.accent
    if (WidgetDragState.removeAware) Box(
        Modifier.zIndex(62f).fillMaxWidth()
            .height(WIDGET_REMOVE_ZONE_BOTTOM_DP.dp),
        contentAlignment = Alignment.TopCenter) {
        Surface(shape = RoundedCornerShape(50),
            color = if (WidgetDragState.removeArmed)
                Color(0xFFE5484D)
                else Color.Black.copy(alpha = .78f),
            shadowElevation = 8.dp,
            modifier = Modifier.padding(top = 40.dp)) {
            Text(if (WidgetDragState.removeArmed)
                    tr("Release to remove")
                else tr("Drag up here to remove"),
                color = Color.White, fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(
                    horizontal = 16.dp, vertical = 9.dp))
        }
    }
    Box(Modifier.zIndex(61f)
        .offset { IntOffset(
            WidgetDragState.topLeftPx.x.toInt(),
            WidgetDragState.topLeftPx.y.toInt()) }
        .size(wDp, hDp)
        .clip(RoundedCornerShape(22.dp))
        .background(theme.tileBg.copy(alpha = .92f))
        .frostedGlass(theme, 22f)
        .border(2.5.dp, colour, RoundedCornerShape(22.dp))
        .padding(12.dp),
        contentAlignment = Alignment.Center) {
        Column(horizontalAlignment =
                Alignment.CenterHorizontally) {
            Text(WidgetDragState.label.ifBlank { tr("Widget") },
                color = theme.homeText, fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(tr("${WidgetDragState.cols}\u00d7") +
                "${WidgetDragState.rows}",
                color = colour, fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold)
        }
    }
}

/** v14 unified icon drag: ONE root-level ghost for page, dock and
 *  App Library drags, so the icon never disappears in-between pages
 *  (v13 page drags offset the icon inside its own page composition —
 *  crossing to another page unmounted it mid-drag). Drop targets
 *  register their root-coordinate bounds here; HomeScreen resolves
 *  every drop centrally (page cell / dock / adjacent page / cancel). */
enum class DragSource { Page, Dock, Library }
enum class DropResult { Placed, Menu, Cancelled, KeptInFolder }

/** v28: measured top edge (dp, root coords) of the vertical dock
 *  frame, so the clock/grid top can align EXACTLY with it on every
 *  screen (Barney). Updated by DockBar layout, only while no drag /
 *  hover-scale is distorting the bounds. */
object DockFrame {
    var topDp by mutableStateOf<Float?>(null)
    // v40: surface the measurement belongs to, so a stale
    // top from the other fold screen is never used to centre
    // the capsule after folding/rotating over another app.
    var screenWidthDp: Int = 0
    var screenHeightDp: Int = 0
}

object DropZones {
    /** v15 live drop feedback while an icon drag is in flight. */
    var hoverDock by mutableStateOf(false)
    /** v19 live dock insertion slot index among favourites. */
    var hoverDockIndex by mutableStateOf<Int?>(null)
    var dockFavKeys: List<String> = emptyList()
    var hoverCell by mutableStateOf<Pair<Int, Pair<Int, Int>>?>(null)
    var dockBounds: androidx.compose.ui.geometry.Rect? = null
    var dockVertical: Boolean = true
    /** key -> root centre, in dock order, for reorder-by-drop. */
    var dockCenters: List<Pair<String, Offset>> = emptyList()
    data class GridGeom(val page: Int, val left: Float, val top: Float,
                        val cellW: Float, val cellH: Float,
                        val columns: Int, val rows: Int,
                        val padVPx: Float = 0f) {
        fun cellAt(center: Offset): Pair<Int, Int>? {
            val c = ((center.x - left) / cellW).toInt()
            val r = ((center.y - top) / cellH).toInt()
            // Small tolerance so dropping on a cell edge still lands.
            if (center.x < left - cellW * 0.35f ||
                center.x > left + cellW * (columns + 0.35f) ||
                center.y < top - cellH * 0.35f ||
                center.y > top + cellH * (rows + 0.35f)) return null
            return c.coerceIn(0, columns - 1) to r.coerceIn(0, rows - 1)
        }
    }
    val grids = mutableMapOf<Int, GridGeom>()
    /** v135: visible widget bounds in root px, so a
     *  home pull starting on a widget belongs to the
     *  widget (scrollable widgets scroll; pull
     *  gestures never also fire). Keyed by widget id. */
    val widgetBounds =
        mutableMapOf<Int, androidx.compose.ui.geometry.Rect>()
    /** v219 (S-GATES b): widget ids whose bounds are
     *  PULL-EXEMPT — tap-only built-ins (the Suggested
     *  / For now shelf) with no scroll or drag surface
     *  for a pull to steal. Native hosted widgets are
     *  never in this set: they own their touches. */
    val widgetPullExempt = mutableSetOf<Int>()
    /** v58: user pages currently on screen (book spread = two). */
    var visiblePages: Set<Int> = emptySet()
    fun gridAt(center: Offset): Pair<GridGeom, Pair<Int, Int>>? {
        // Prefer a grid whose strict bounds contain the point (book mode
        // shows two pages; tolerance must not steal the neighbour's drop).
        for (g in grids.values) {
            if (center.x in g.left..(g.left + g.cellW * g.columns) &&
                center.y in g.top..(g.top + g.cellH * g.rows))
                g.cellAt(center)?.let { return g to it }
        }
        for (g in grids.values) g.cellAt(center)?.let { return g to it }
        return null
    }
    fun updateHover(center: Offset) {
        val newDock = inDock(center)
        val newIndex = if (!newDock) null else {
            val dragged = IconDragGhost.sourceKey
            val favCenters = dockCenters.filter {
                it.first in dockFavKeys && it.first != dragged }
            val along = if (dockVertical) center.y else center.x
            favCenters.count { (_, c) ->
                (if (dockVertical) c.y else c.x) < along }
        }
        if (newIndex != hoverDockIndex && newIndex != null &&
            IconDragGhost.active) Haptics.hover()
        hoverDockIndex = newIndex
        val newCell = gridAt(center)?.let { (g, cell) -> g.page to cell }
        // v16 drag-hover tick when the target cell/dock changes.
        if (IconDragGhost.active &&
            (newCell != hoverCell && newCell != null || newDock != hoverDock))
            Haptics.hover()
        hoverDock = newDock
        hoverCell = newCell
    }
    fun clearHover() { hoverDock = false; hoverCell = null; hoverDockIndex = null }
    fun inDock(center: Offset): Boolean {
        val b = dockBounds ?: return false
        return center.x in (b.left - 26f)..(b.right + 26f) &&
            center.y in (b.top - 26f)..(b.bottom + 26f)
    }
}

@Composable
fun DockBar(favourites: List<AppEntry>, recents: List<AppEntry>, vertical: Boolean,
            prefs: Prefs? = null, allApps: List<AppEntry> = emptyList(),
            suggestedKeys: Set<String> = emptySet(),
            maxExtentDp: Int = 10000, onAddDock: (() -> Unit)? = null,
            searchStyle: String = "separate",
            dotColour: Color = Color.Unspecified,
            onDeviceSearch: () -> Unit = {},
            onGoogleSearch: () -> Unit = {},
            onMoveDockApp: (AppEntry, Int) -> Unit = { _, _ -> },
            onIconDrop: (AppEntry, DragSource, Int, Offset, Float) -> DropResult =
                { _, _, _, _, _ -> DropResult.Cancelled },
            onLongPress: (AppEntry) -> Unit) {
    // Favourites, divider, then exactly up to 2 recent apps (v5: Barnabas
    // said 2 recents are enough, prefer bigger icons with the freed space).
    // v71 (Dávid): pinned/dock-set apps FIRST, always —
    // the old capacity maths reserved 2 slots for recents
    // before favourites, so a slab bottom dock showed
    // 1 pinned + 2 recents. Recents now only fill slots
    // left over while icons stay readable; pinned icons
    // shrink to fit instead of disappearing.
    // v79 ROOT CAUSE (Barney: half the fused search
    // buttons disappeared in a side dock): the fused
    // section lives INSIDE the dock surface, but icon
    // sizing used the whole extent, so the column
    // overflowed and Surface clipped the last dot.
    // Reserve the fused section's extent first.
    val fitExtentDp = maxExtentDp -
        if (searchStyle == "fused")
            fusedSearchExtraDp(vertical) else 0
    val (favCount, recentCount) = dockSlotCounts(
        favourites.size, recents.size, fitExtentDp,
        vertical = vertical)
    val favs = favourites.take(favCount)
    val recs = recents.take(recentCount)
    // v11 customisable dock: fewer pinned icons -> slightly larger icons
    // and a dock that shrinks to fit (centred by its parent), instead of a
    // fixed slab with empty space. Max stays 5 favourites + 2 recents.
    val total = favs.size + recs.size
    // v14 bottom-dock layout match: on a narrow (cover) screen the dock
    // icons scale down to fit beside the search pill instead of the
    // stretched/overlapping layout in Barnabas's screenshot.
    // v71: fit against the real chrome (20dp padding +
    // 6dp gaps + divider) so 5 pinned apps shrink into a
    // narrow bottom dock instead of overflowing it.
    // v72: fit against the icons' real intrinsic width
    // (AppIcon/FolderIcon 5% padding each side = x1.10)
    // — ignoring it overflowed the Row and clipped the
    // last icon against the dock's rounded end.
    val iconSize = dockIconSizeDp(total, fitExtentDp,
        divider = recs.isNotEmpty(), vertical = vertical)
    var dockDragOffset by remember { mutableStateOf(Offset.Zero) }
    val dockDensity = LocalDensity.current
    val dockConfig = LocalConfiguration.current
    @Composable
    fun DockIcon(app: AppEntry, favIndex: Int? = null) {
        val isDragging = IconDragGhost.sourceKey == appKey(app)
        var rootCenter by remember { mutableStateOf(Offset.Zero) }
        // The slot stays as a faint placeholder; the real icon is the
        // root-level ghost following the finger (never clipped).
        Box(Modifier.alpha(if (isDragging) 0.18f else 1f)
            .onGloballyPositioned { coords ->
                if (!isDragging) {
                    rootCenter = coords.positionInRoot() +
                        Offset(coords.size.width / 2f, coords.size.height / 2f)
                    // Register centre for drop-reorder maths.
                    val key = appKey(app)
                    DropZones.dockCenters =
                        (DropZones.dockCenters.filter { it.first != key } +
                            (key to rootCenter))
                            .sortedBy { if (vertical) it.second.y else it.second.x }
                }
            }) {
            val dragStart = {
                dockDragOffset = Offset.Zero
                IconDragGhost.begin(app, DragSource.Dock, -1, rootCenter,
                    iconSize, onMenu = { onLongPress(app) }) }
            val dragMove: (Offset) -> Unit = {
                dockDragOffset += it
                IconDragGhost.move(rootCenter + dockDragOffset) }
            val dragEnd = { dockDragOffset = Offset.Zero }
            val dragCancel = { dockDragOffset = Offset.Zero }
            val folder = if (app.packageName == "folder")
                prefs?.folderById(app.className) else null
            // v136: dock reorder without drag (pinned
            // favourites only; recents/smart fill are
            // not pinned, so no move is offered there).
            val dockActions: List<A11yAction> = buildList {
                if (favIndex != null) {
                    a11yMoveActions(favIndex, favs.size)
                        .forEach { move ->
                            add(tr(if (move == A11yMove.Earlier)
                                    "Move earlier in dock"
                                    else "Move later in dock") to {
                                onMoveDockApp(app,
                                    if (move == A11yMove.Earlier)
                                        -1 else 1)
                                Unit })
                        }
                }
                if (onAddDock != null)
                    add(tr("Customise dock") to {
                        onAddDock.invoke(); Unit })
            }
            if (folder != null) FolderIcon(folder, allApps, false,
                iconSize = iconSize, entry = app, onLongPress = onLongPress,
                onIconDragStart = dragStart, onIconDrag = dragMove,
                onIconDragEnd = dragEnd, onIconDragCancel = dragCancel,
                a11yActions = dockActions)
            else AppIcon(app, false, onLongPress, iconSize = iconSize, dragManaged = true,
                suggested = appKey(app) in suggestedKeys,
                onIconDragStart = dragStart, onIconDrag = dragMove,
                onIconDragEnd = dragEnd, onIconDragCancel = dragCancel,
                a11yActions = dockActions)
        }
    }
    SideEffect { DropZones.dockFavKeys = favs.map { appKey(it) } }
    val dockHover = DropZones.hoverDock && IconDragGhost.app != null
    // v19 live insertion slot: the dock makes space where the dragged
    // icon will land. Hidden when hovering an icon centre (that drop
    // makes a folder instead) or when the dock is already full.
    val ghostKey = IconDragGhost.sourceKey
    val nearCentre = dockHover && DropZones.dockCenters.any { (k, c) ->
        k != ghostKey && k in DropZones.dockFavKeys &&
            (c - IconDragGhost.centerPx).getDistance() <
                with(LocalDensity.current) { 30.dp.toPx() } }
    val slotIndex = if (dockHover && !nearCentre &&
        (ghostKey in DropZones.dockFavKeys || favs.size < 5))
        DropZones.hoverDockIndex else null
    @Composable
    fun InsertionSlot() {
        val slotSize by animateDpAsState(iconSize.dp, tween(180), label = "dockSlot")
        // v72: reserve the icon's full intrinsic slot
        // (x1.10 width incl. AppIcon padding) so the
        // dock doesn't jump/clip when the slot appears.
        Box(Modifier.size(width = slotSize * 1.10f,
                height = slotSize)
            .clip(RoundedCornerShape(18.dp))
            .background(LocalDuoTheme.current.accent.copy(alpha = .22f))
            .border(2.dp, LocalDuoTheme.current.accent.copy(alpha = .85f),
                RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center) {
            Box(Modifier.size(8.dp).clip(CircleShape)
                .background(LocalDuoTheme.current.accent))
        }
    }
    val frameless = prefs?.dockFrameless == true && !dockHover
    Surface(shape = RoundedCornerShape(26.dp),
        color = if (frameless) Color.Transparent
                else if (dockHover) LocalDuoTheme.current.accent.copy(alpha = .38f)
                else LocalDuoTheme.current.dockBg,
        shadowElevation = if (frameless) 0.dp
            else if (dockHover) 12.dp else 4.dp,
        modifier = Modifier.scale(if (dockHover) 1.05f else 1f)
            .onGloballyPositioned { coords ->
                DropZones.dockBounds = coords.boundsInRoot()
                DropZones.dockVertical = vertical
                // v28 measured dock-frame top for clock alignment.
                // Skipped while hover-scaled / dragging (bounds move)
                // and for the bottom dock (its top is not the anchor).
                if (vertical && !dockHover && IconDragGhost.app == null) {
                    val top = with(dockDensity) {
                        coords.positionInRoot().y.toDp().value }
                    val prev = DockFrame.topDp
                    if (prev == null || kotlin.math.abs(prev - top) > 0.5f)
                        DockFrame.topDp = top
                    DockFrame.screenWidthDp = dockConfig.screenWidthDp
                    DockFrame.screenHeightDp = dockConfig.screenHeightDp
                }
            }
            .border(if (frameless) 0.dp
                    else if (dockHover) 2.5.dp else 1.dp,
                if (frameless) Color.Transparent
                else if (dockHover) LocalDuoTheme.current.accent
                else LocalDuoTheme.current.border, RoundedCornerShape(26.dp))
            .then(if (frameless) Modifier
                else Modifier.frostedGlass(
                    LocalDuoTheme.current, 26f))) {
        if (favs.isEmpty() && recs.isEmpty()) {
            Box(Modifier.padding(10.dp).size(54.dp)
                .height(if (vertical) 54.dp
                    else (BOTTOM_DOCK_HEIGHT_DP - 20f).dp)
                .clip(CircleShape)
                .background(LocalDuoTheme.current.chipBg)
                .clickable { onAddDock?.invoke() }
                .a11yMergedButton(tr("Customise dock")) {
                    onAddDock?.invoke() },
                contentAlignment = Alignment.Center) {
                Text("+", color = LocalDuoTheme.current.onSheet, fontSize = 26.sp, fontWeight = FontWeight.Light)
            }
        // v20: spaced arrangement — icon backgrounds were fused into
        // one continuous slab (no gap between AppIcon tiles).
        // v24: padding 6 -> 10dp so notification dots / suggested
        // sparkle (which offset outside the icon) are not cut
        // off by the dock frame (Surface clips to its shape).
        } else if (vertical) Column(Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            favs.forEachIndexed { i, app ->
                if (slotIndex == i) InsertionSlot()
                DockIcon(app, favIndex = i)
            }
            if (slotIndex != null && slotIndex >= favs.size) InsertionSlot()
            if (recs.isNotEmpty()) {
                Box(Modifier.padding(vertical = 1.dp).width(32.dp).height(1.dp).background(LocalDuoTheme.current.onSheet.copy(alpha = DOCK_DIVIDER_ALPHA)))
                recs.forEach { DockIcon(it) }
            }
            if (searchStyle == "fused") {
                Box(Modifier.padding(vertical = 1.dp).width(32.dp).height(1.dp).background(LocalDuoTheme.current.onSheet.copy(alpha = DOCK_DIVIDER_ALPHA)))
                // v78 (Barney): fused search in a
                // side dock stays VERTICAL.
                FusedSearchSection(vertical = true,
                    dotColour = dotColour,
                    providerId = prefs?.searchProvider ?: "google",
                    prefs = prefs,
                    onDeviceSearch = onDeviceSearch,
                    onGoogleSearch = onGoogleSearch)
            }
        // v76: fixed 92dp surface height (shared band
        // geometry) so dock placement/centre can never
        // drift with icon size or page.
        } else Row(Modifier.height(BOTTOM_DOCK_HEIGHT_DP.dp)
            .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            favs.forEachIndexed { i, app ->
                if (slotIndex == i) InsertionSlot()
                DockIcon(app, favIndex = i)
            }
            if (slotIndex != null && slotIndex >= favs.size) InsertionSlot()
            if (recs.isNotEmpty()) {
                Box(Modifier.padding(horizontal = 1.dp).width(1.dp).height(32.dp).background(LocalDuoTheme.current.onSheet.copy(alpha = DOCK_DIVIDER_ALPHA)))
                recs.forEach { DockIcon(it) }
            }
            if (searchStyle == "fused") {
                Box(Modifier.padding(horizontal = 1.dp).width(1.dp).height(32.dp).background(LocalDuoTheme.current.onSheet.copy(alpha = DOCK_DIVIDER_ALPHA)))
                FusedSearchSection(vertical = true,
                    dotColour = dotColour,
                    providerId = prefs?.searchProvider ?: "google",
                    prefs = prefs,
                    onDeviceSearch = onDeviceSearch,
                    onGoogleSearch = onGoogleSearch)
            }
        }
    }
}

@Composable
fun SearchDot(label: String, bg: Color, fg: Color,
              sizeDp: Float = 42f,
              onLongClick: (() -> Unit)? = null,
              // v136: spoken name; "" = decorative morph
              // copy, no TalkBack stop.
              description: String = label,
              onClick: () -> Unit) {
    // Small dot integrated at the bottom of the side bar; tap opens search.
    // v23: subtle indigo/teal tint (v19 scheme family) — not the
    // dull dark grey of v21, not purple/multicolour.
    // v47: glyph contrast follows the dot colour — in
    // Boo(k) Darker the accent is white, so a white glyph
    // on the white dot was invisible.
    val glyph = if (bg.luminance() > 0.6f) Color.Black else fg
    Surface(shape = CircleShape, color = bg,
        modifier = Modifier.size(sizeDp.dp)
            .then(if (description.isEmpty())
                Modifier.a11yClear()
                else Modifier.semantics {
                    contentDescription = description
                    role = Role.Button })
            .combinedClickable(onClick = onClick,
                onClickLabel = description.ifEmpty { null },
                onLongClick = onLongClick,
                onLongClickLabel = if (onLongClick != null)
                    tr("Search options") else null)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(label, color = glyph, fontSize = 17.sp, lineHeight = 17.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.a11yClear())
        }
    }
}

/** v77 (Dávid): search buttons fused into the dock
 *  surface after a separator — no gap, no separate
 *  pill. Vertical = column (bottom dock), horizontal
 *  = row (side dock). */
@Composable
fun FusedSearchSection(vertical: Boolean,
                       dotColour: Color = Color.Unspecified,
                       providerId: String = "google",
                       prefs: Prefs? = null,
                       onDeviceSearch: () -> Unit,
                       onGoogleSearch: () -> Unit) {
    val provider = searchProviderOf(providerId)
    val dot = if (vertical) 36f else 32f
    // v78 (Barney): long-press the search buttons
    // area for the search options pop-up.
    var optionsOpen by remember { mutableStateOf(false) }
    if (optionsOpen && prefs != null)
        SearchOptionsDialog(prefs) { optionsOpen = false }
    val longPress: (() -> Unit)? =
        if (prefs != null) ({ Haptics.pickup()
            optionsOpen = true }) else null
    @Composable fun Dots() {
        SearchDot(provider.mark,
            if (provider.id == "google")
                Color.White.copy(alpha = .92f)
            else provider.brand,
            if (provider.id == "google")
                Color(0xFF4285F4) else Color.White,
            sizeDp = dot, onLongClick = longPress,
            description = tr("Search with") + " " +
                provider.name) {
            onGoogleSearch() }
        SearchDot("\u2315",
            if (dotColour == Color.Unspecified)
                LocalDuoTheme.current.accent else dotColour,
            Color.White, sizeDp = dot,
            onLongClick = longPress,
            description = tr("Search this phone")) {
            onDeviceSearch() }
    }
    if (vertical) Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally) { Dots() }
    else Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically) { Dots() }
}

@Composable
fun SearchDots(vertical: Boolean, dotColour: Color = Color.Unspecified,
               providerId: String = "google",
               prefs: Prefs? = null,
               onDeviceSearch: () -> Unit, onGoogleSearch: () -> Unit) {
    val provider = searchProviderOf(providerId)
    var optionsOpen by remember { mutableStateOf(false) }
    if (optionsOpen && prefs != null)
        SearchOptionsDialog(prefs) { optionsOpen = false }
    val longPress: (() -> Unit)? =
        if (prefs != null) ({ Haptics.pickup()
            optionsOpen = true }) else null
    // v4: dots sit inside one translucent pill matching the dock surface, so
    // they read as part of the side bar rather than detached white circles.
    // v17: fixed footprint (54x104 / 104x54) + same pale border as the
    // fused Library pill, so home and Library pills are pixel-identical.
    val frameless = prefs?.dockFrameless == true
    Surface(shape = RoundedCornerShape(26.dp),
        color = if (frameless) Color.Transparent
            else LocalDuoTheme.current.dockBg,
        shadowElevation = if (frameless) 0.dp else 10.dp,
        modifier = Modifier.size(if (vertical) 54.dp else 104.dp,
                if (vertical) 104.dp else 54.dp)
            .border(if (frameless) 0.dp else 1.dp,
                if (frameless) Color.Transparent
                else LocalDuoTheme.current.border,
                RoundedCornerShape(26.dp))) {
        if (vertical) Column(Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            SearchDot(provider.mark,
                if (provider.id == "google")
                    Color.White.copy(alpha = .92f)
                else provider.brand,
                if (provider.id == "google")
                    Color(0xFF4285F4) else Color.White,
                onLongClick = longPress,
                description = tr("Search with") + " " +
                    provider.name) {
                onGoogleSearch() }
            // v24: purple back on the Boo(k) Search button only.
            SearchDot("\u2315", if (dotColour == Color.Unspecified) LocalDuoTheme.current.accent else dotColour, Color.White, onLongClick = longPress,
            description = tr("Search this phone")) {
            onDeviceSearch() }
        } else Row(Modifier.fillMaxSize().padding(6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            SearchDot(provider.mark,
                if (provider.id == "google")
                    Color.White.copy(alpha = .92f)
                else provider.brand,
                if (provider.id == "google")
                    Color(0xFF4285F4) else Color.White,
                onLongClick = longPress,
                description = tr("Search with") + " " +
                    provider.name) {
                onGoogleSearch() }
            SearchDot("\u2315", if (dotColour == Color.Unspecified) LocalDuoTheme.current.accent else dotColour, Color.White, onLongClick = longPress,
            description = tr("Search this phone")) {
            onDeviceSearch() }
        }
    }
}

/**
 * Google Discover page (v4). v3 embedded google.com/discover, which is an
 * app-only deep link and returns 404 on the web — Barnabas's screenshot
 * proved it. Verified with a mobile UA from the build VM (16 Dec 2026):
 * google.com/discover -> 404; google.com/ -> 200 (mobile homepage shows
 * Discover cards below search when signed in); news.google.com/foryou ->
 * 200 via sign-in redirect (personalised For You feed when signed in).
 * Source is selectable in settings: homepage feed / Google News For You /
 * Google app hand-off. Honest limit remains: no public API embeds the real
 * Discover feed in a third-party launcher, and Google sometimes blocks
 * sign-in inside embedded WebViews; the Chrome mobile UA usually avoids it.
 */
fun discoverUrl(source: String): String = when (source) {
    "news" -> "https://news.google.com/foryou"
    else -> "https://www.google.com/"
}

@Composable
fun DiscoverPage(prefs: Prefs, modifier: Modifier = Modifier,
                 inner: Boolean = true,
                 bottomInsetDp: Int = 112,
                 onNewsSettings: () -> Unit = {}) {
    // v5: full-bleed feed, no title-bar chrome. Default source is the native
    // RSS card feed (DiscoverFeed.kt) because the Google News/homepage
    // WebView scrolled sluggishly on device; web sources remain selectable
    // with hardware layer + cache, and Google app hand-off always works.
    // Content is inset by the pager padding (rail width) in HomeScreen, and
    // floating controls sit inside that inset, so dock/search dots/island
    // never overlap the feed.
    val context = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }
    // v53: WebView scroll-edge fade distances (px).
    var webTopPx by remember { mutableIntStateOf(0) }
    var webMoreBelow by remember { mutableStateOf(false) }
    var feedRefresh by remember { mutableIntStateOf(0) }
    val source = prefs.discoverSource
    // v36 (Barney): leaving Discover clears the scrolled flag
    // (a stale flag would trap back on other pages); the
    // up-arrow / back-to-top tick scrolls web sources too —
    // native feeds listen for the same tick in DiscoverFeed.
    DisposableEffect(Unit) {
        onDispose { DiscoverReset.scrolled = false } }
    LaunchedEffect(DiscoverReset.topTick) {
        if (DiscoverReset.topTick > 0) {
            try { webView?.scrollTo(0, 0) } catch (e: Throwable) { }
        }
    }
    // v191 (audit H10): a WebView source created while
    // Discover was only pager-composed beside Home has
    // not loaded yet; load it the moment Discover
    // becomes the settled page.
    LaunchedEffect(DiscoverVisibility.visible) {
        if (DiscoverVisibility.visible) {
            val v = webView
            if (v != null && v.url == null) {
                val wanted = discoverUrl(source)
                v.tag = wanted
                try { v.loadUrl(wanted) } catch (e: Throwable) { }
            }
        }
    }
    // v17: Discover never runs edge-to-edge. Side padding scales with
    // the pane: a book half gets a slight inset, full-screen inner
    // gets a proper aesthetic margin (Barney's screenshots).
    BoxWithConstraints(modifier.fillMaxSize()) {
      // v18: outer screen gets a little less padding (Barney).
      val sidePad = if (inner) (maxWidth * 0.05f).coerceIn(16.dp, 56.dp)
                    else (maxWidth * 0.025f).coerceIn(6.dp, 12.dp)
      // v33 (Barney): Discover fades at its edges and NEVER
      // runs behind the dock — the whole feed viewport ends
      // above the bottom dock/search pill.
      Box(Modifier.fillMaxSize().padding(start = sidePad,
          end = sidePad, bottom = bottomInsetDp.dp)) {
        // v25 Entertainment / Combined left-page modes.
        if (prefs.leftPageMode == "entertainment" ||
            prefs.leftPageMode == "combined") {
            EntertainmentFeed(prefs, feedRefresh, Modifier.fillMaxSize(),
                compact = !inner, combined = prefs.leftPageMode == "combined",
                onPullRefresh = { feedRefresh++ })
        } else when (source) {
            "feed" -> NativeNewsFeed(prefs, feedRefresh, Modifier.fillMaxSize(),
                compact = !inner, onPullRefresh = { feedRefresh++ })
            "app" -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(tr("Discover opens in the Google app."), color = LocalDuoTheme.current.homeText, fontSize = 15.sp)
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = { openDiscover(context) }, shape = RoundedCornerShape(50)) {
                        Text(tr("Open Discover"))
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = onNewsSettings, shape = RoundedCornerShape(50)) {
                        Text(tr("News settings"), color = LocalDuoTheme.current.homeText) }
                }
            }
            else -> {
                AndroidView(
                    modifier = Modifier.fillMaxSize()
                        .verticalScrollEdgeFadeDistances(
                            webTopPx.toFloat(),
                            if (webMoreBelow) Float.MAX_VALUE else 0f,
                            bottomFadeDp = 72f),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webView = this
                            tag = discoverUrl(source)
                            // v5 perf: hardware layer + default cache; the
                            // sluggish scroll was partly software compositing
                            // inside the pager.
                            setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                            settings.cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            settings.loadsImagesAutomatically = true
                            settings.mediaPlaybackRequiresUserGesture = true
                            settings.userAgentString =
                                "Mozilla/5.0 (Linux; Android 14; SM-F956B) AppleWebKit/537.36 " +
                                "(KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                            val cookies = CookieManager.getInstance()
                            cookies.setAcceptCookie(true)
                            cookies.setAcceptThirdPartyCookies(this, true)
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                    val url = request.url
                                    val host = url.host ?: ""
                                    val stayInPage = host == "google.com" || host.endsWith(".google.com") ||
                                        host == "google.co.uk" || host.endsWith(".google.co.uk") ||
                                        host == "gstatic.com" || host.endsWith(".gstatic.com")
                                    return if (stayInPage) false else {
                                        try {
                                            val i = Intent(Intent.ACTION_VIEW, url)
                                            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            context.startActivity(i)
                                        } catch (e: Exception) { }
                                        true
                                    }
                                }
                                override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                                    loading = true
                                }
                                // v32: a WebView renderer crash must
                                // not kill the home app process.
                                override fun onRenderProcessGone(
                                    view: WebView,
                                    detail: android.webkit.RenderProcessGoneDetail
                                ): Boolean {
                                    loading = false
                                    try { view.destroy() } catch (e: Throwable) { }
                                    return true
                                }
                                override fun onPageFinished(view: WebView, url: String?) {
                                    loading = false
                                    webTopPx = view.scrollY
                                    webMoreBelow =
                                        view.canScrollVertically(1)
                                    CookieManager.getInstance().flush()
                                }
                            }
                            setOnScrollChangeListener { v, _, scrollY, _, _ ->
                                DiscoverReset.scrolled = scrollY > 240
                                webTopPx = scrollY
                                webMoreBelow =
                                    v.canScrollVertically(1) }
                            // v191 (audit H10): no load on
                            // the launch/prefetch path — the
                            // page loads when Discover is the
                            // settled page (see the visibility
                            // effect in DiscoverPage) or when
                            // update() runs while visible.
                            if (DiscoverVisibility.visible)
                                loadUrl(discoverUrl(source))
                        }
                    },
                    update = { view ->
                        webView = view
                        val wanted = discoverUrl(source)
                        if (view.tag != wanted) {
                            view.tag = wanted
                            if (DiscoverVisibility.visible)
                                view.loadUrl(wanted)
                        } else if (DiscoverVisibility.visible &&
                            view.url == null) {
                            view.loadUrl(wanted)
                        }
                    }
                )
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter))
            }
        }
        // Minimal floating controls, inside the feed inset (top-left so the
        // top-right island corner stays clear).
        if (source != "app") Row(
            modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = CircleShape, color = LocalDuoTheme.current.sheet,
                modifier = Modifier.size(36.dp).clickable {
                    // v26: Entertainment/Combined refresh the feed
                    // too (was webView?.reload() on a null WebView).
                    if (source == "feed" ||
                        prefs.leftPageMode == "entertainment" ||
                        prefs.leftPageMode == "combined") feedRefresh++
                    else webView?.reload()
                }) {
                // v23: vector glyph, exactly centred — the ↻ text
                // glyph sat off-centre in its circle (font metrics).
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    DuoGlyph("refresh", LocalDuoTheme.current.onSheet, 19.dp)
                }
            }
            Surface(shape = RoundedCornerShape(50), color = LocalDuoTheme.current.sheet,
                modifier = Modifier.height(36.dp).clickable { openDiscover(context) }) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                    Text(tr("Google app \u203a"), color = LocalDuoTheme.current.link, fontSize = 13.sp)
                }
            }
            // v12: news settings button right on the Discover page.
            Surface(shape = CircleShape, color = LocalDuoTheme.current.sheet,
                modifier = Modifier.size(36.dp).clickable { onNewsSettings() }) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    DuoGlyph("gear", LocalDuoTheme.current.onSheet, 19.dp)
                }
            }
        }
        // v36 (Barney): scrolled down -> up-arrow back to top.
        // Sits inside the feed viewport (above the dock inset).
        AnimatedVisibility(visible = DiscoverReset.scrolled,
            enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.BottomEnd)
                .padding(14.dp)) {
            Surface(shape = CircleShape,
                color = LocalDuoTheme.current.sheet,
                shadowElevation = 6.dp,
                modifier = Modifier.size(46.dp)
                    .border(1.dp, LocalDuoTheme.current.border, CircleShape)
                    .semantics { contentDescription = tr("Back to top") }
                    .clickable { Haptics.toggle(); DiscoverReset.topTick++ }) {
                Box(Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center) {
                    DuoGlyph("chevronUp",
                        LocalDuoTheme.current.onSheet, 22.dp)
                }
            }
        }
      }
    }
}

/** v191 (audit H5): cap on the usage tie-break in
 *  searchApps — usage may only order apps whose
 *  scores are IDENTICAL, and even there its weight
 *  is bounded so the ranking stays deterministic
 *  in shape (score classes can never be crossed). */
const val SEARCH_USAGE_TIEBREAK_CAP = 50

/** v7: ONE search implementation for App Library + search overlay. v6 had
 *  two different filters (library: label/category contains, unranked;
 *  overlay: +package, ranked, category chip could silently empty results),
 *  so the same query behaved differently in each place. */
fun searchApps(apps: List<AppEntry>, query: String, category: String? = null,
               usage: Map<String, Int> = emptyMap(),
               describedScores: Map<String, Int>? = null):
        List<AppEntry> {
    val q = query.trim().lowercase()
    val base = if (category != null) apps.filter { it.category == category } else apps
    if (q.isEmpty()) return base
    // v19 predictive ranking: exact/prefix first, then word-prefix,
    // substring, initials, subsequence and typo-tolerant (edit
    // distance) matches — "mesenger", "fb" and "g maps" all land.
    // v62 (Barney video): within a score band the apps he
    // actually opens win, then score, then A-Z — "mes" must
    // put Messages/Messenger above Measure, and the order must
    // be identical on every keystroke (no reordering lag).
    // v146 describe-it: a described need ("edit my
    // photos") ranks concept matches in the same
    // list, below exact/prefix name matches.
    // v217 (S1): the caller may hand in the describe
    // scores it already computed for the same query
    // (the search overlay's Best-matches pass), so
    // the full app-set describe scan runs ONCE per
    // keystroke there instead of twice. Null (the
    // Library and the in-page filter) keeps the
    // original internal computation, unchanged.
    val described = describedScores
        ?: describeSearchApps(base, query,
            intentBoosts = usage)
            .associate { it.app.packageName to it.score }
    return base.mapNotNull { app ->
        val score = minOf(predictiveScore(app, q),
            described[app.packageName] ?: Int.MAX_VALUE)
        if (score == Int.MAX_VALUE) null else app to score
    }.sortedWith(compareBy({ it.second },
        { -minOf(usage[it.first.packageName] ?: 0,
            SEARCH_USAGE_TIEBREAK_CAP) },
        { it.first.label.lowercase() },
        { it.first.packageName }))
        .map { it.first }
}

private fun levenshtein(a: String, b: String): Int {
    if (kotlin.math.abs(a.length - b.length) > 2) return 99
    var prev = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        val cur = IntArray(b.length + 1); cur[0] = i
        for (j in 1..b.length) {
            cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1,
                prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
        }
        prev = cur
    }
    return prev[b.length]
}

private fun isSubsequence(needle: String, hay: String): Boolean {
    var i = 0
    for (c in hay) if (i < needle.length && c == needle[i]) i++
    return i == needle.length
}

/** Lower = better. Int.MAX_VALUE = no match. */
fun predictiveScore(app: AppEntry, q: String): Int {
    val label = app.label.lowercase()
    val words = label.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
    val initials = words.joinToString("") { it.take(1) }
    return when {
        label == q -> 0
        label.startsWith(q) -> 10 + label.length
        words.any { it.startsWith(q) } -> 100 + label.length
        q.split(' ').all { part -> words.any { it.startsWith(part) } } &&
            q.contains(' ') -> 150 + label.length
        label.contains(q) -> 200 + label.indexOf(q)
        initials.startsWith(q.replace(" ", "")) -> 300
        app.category.lowercase().startsWith(q) -> 400
        app.packageName.lowercase().contains(q) -> 500
        words.any { levenshtein(it, q) <= if (q.length <= 4) 1 else 2 } -> 600
        q.length >= 3 && isSubsequence(q.replace(" ", ""), label.replace(" ", "")) -> 700
        else -> Int.MAX_VALUE
    }
}

/** Fuzzy match for settings/category prediction chips. */
fun predictiveTextMatch(text: String, q: String): Boolean {
    val t = text.lowercase()
    return t.contains(q) || t.split(' ').any {
        it.startsWith(q) || levenshtein(it, q) <= 1 } ||
        (q.length >= 3 && isSubsequence(q, t.replace(" ", "")))
}

/** v19 web search predictions (Google suggest endpoint), fetched
 *  off-main with a short timeout; empty on any failure/offline. */
fun fetchWebSuggestions(query: String): List<String> = try {
    val url = java.net.URL("https://suggestqueries.google.com/complete/search?client=firefox&q=" +
        java.net.URLEncoder.encode(query, "UTF-8"))
    val conn = url.openConnection() as java.net.HttpURLConnection
    conn.connectTimeout = 2500; conn.readTimeout = 2500
    conn.setRequestProperty("User-Agent", "Mozilla/5.0")
    val body = conn.inputStream.bufferedReader().readText()
    val arr = org.json.JSONArray(body).optJSONArray(1)
    if (arr == null) emptyList()
    else (0 until minOf(arr.length(), 6)).map { arr.optString(it) }
        .filter { it.isNotBlank() }
} catch (e: Exception) { emptyList() }

/** Recent Boo(k) Search queries, on-device only. */
object RecentSearches {
    private fun sp(context: Context) =
        context.getSharedPreferences("foldio_search", Context.MODE_PRIVATE)
    fun load(context: Context): List<String> =
        sp(context).getString("recent", "")?.split('\n')
            ?.filter { it.isNotBlank() } ?: emptyList()
    fun save(context: Context, query: String) {
        val q = query.trim(); if (q.length < 2) return
        val next = (listOf(q) + load(context).filter {
            !it.equals(q, ignoreCase = true) }).take(8)
        sp(context).edit().putString("recent", next.joinToString("\n")).apply()
    }
    fun clear(context: Context) { sp(context).edit().remove("recent").apply() }
}

/** Book centre divider styles: soft spine fold (default), hairline,
 *  dotted, accent colour, or a thicker rule. */
@Composable
fun BookDivider(style: String, modifier: Modifier = Modifier) {
    val theme = LocalDuoTheme.current
    when (style) {
        "hairline" -> Box(modifier.width(1.dp)
            .background(theme.homeText.copy(alpha = .18f)))
        "thick" -> Box(modifier.width(6.dp).clip(RoundedCornerShape(3.dp))
            .background(theme.homeText.copy(alpha = .28f)))
        "accent" -> Box(modifier.width(2.dp)
            .background(theme.accent.copy(alpha = .85f)))
        "dotted" -> Canvas(modifier.width(4.dp)) {
            val step = 14.dp.toPx(); val r = 1.8.dp.toPx()
            var y = step / 2
            while (y < size.height) {
                drawCircle(theme.homeText.copy(alpha = .4f), r,
                    Offset(size.width / 2, y))
                y += step
            }
        }
        else -> Box(modifier.width(40.dp).background(Brush.horizontalGradient(listOf(
            Color.Transparent,
            Color.Black.copy(alpha = .10f),
            Color.Black.copy(alpha = .30f),
            Color.White.copy(alpha = .14f),
            Color.Black.copy(alpha = .08f),
            Color.Transparent))))
    }
}

@OptIn(ExperimentalFoundationApi::class)
/** Folder name from the two apps: shared category if they match. */
fun defaultFolderName(prefs: Prefs, apps: List<AppEntry>,
                      keyA: String, keyB: String): String {
    val byKey = apps.associateBy { appKey(it) }
    val a = byKey[keyA]; val b = byKey[keyB]
    return if (a != null && b != null && a.category == b.category &&
        a.category != "Other") a.category else "Folder"
}

/** v20 page-edit icon button: intuitive glyph + tiny label, much
 *  smaller than the old text buttons (Barney). */
/** v23: page-edit Settings styled like the Done pill (Barney). */
/** v69 (Barney slab screenshot: "Setting/s" wrapped
 *  and clipped): pill label size by translated length
 *  so Settings/Done stay one line on narrow bars.
 *  Pure, tested. */
fun editPillFontSp(label: String): Float = when {
    label.length <= 8 -> 15f
    label.length <= 11 -> 13.5f
    label.length <= 14 -> 12f
    else -> 11f
}

@Composable
fun EditSettingsPill(compact: Boolean = false,
                     onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(50), color = Color.Transparent,
        modifier = Modifier.clickable { onClick() }
            .a11yMergedButton(tr("Settings")) { onClick() }) {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.background(accentGradient(LocalDuoTheme.current))
                .padding(horizontal = if (compact) 10.dp
                    else 16.dp, vertical = 9.dp)) {
            DuoGlyph("gear", Color.White,
                if (compact) 14.dp else 16.dp)
            val settingsLabel = tr("Settings")
            Text(settingsLabel, color = Color.White,
                fontWeight = FontWeight.Bold, maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                fontSize = editPillFontSp(settingsLabel).sp)
        }
    }
}

/** v61: page-edit toolbar label size — shrink long
 *  translations to fit the 56dp button on one centred
 *  line instead of clipping. Pure, tested. */
fun editLabelFontSp(label: String): Float = when {
    label.length <= 7 -> 9.5f
    label.length <= 9 -> 9f
    label.length <= 11 -> 8.2f
    label.length <= 13 -> 7.6f
    label.length <= 16 -> 7f
    else -> 6.5f
}

@Composable
fun EditIconButton(glyph: String, label: String, enabled: Boolean = true,
                   selected: Boolean = false, danger: Boolean = false,
                   description: String = label,
                   widthDp: Float = 56f, onClick: () -> Unit) {
    val theme = LocalDuoTheme.current
    val tint = if (danger) Color(0xFFE5483F) else bookTint(label)
    Column(horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(widthDp.dp).height(58.dp)
            .alpha(if (enabled) 1f else .35f)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) tint.copy(alpha = .22f)
                else Color.Transparent)
            .border(if (selected) 1.5.dp else 0.dp,
                tint.copy(alpha = if (selected) .8f else 0f),
                RoundedCornerShape(16.dp))
            .clickable(enabled = enabled) { onClick() }
            .a11yMergedButton(tr(description),
                selected = if (selected) true else null) {
                if (enabled) onClick() }
            .padding(vertical = 3.dp)) {
        // v48: v46 tinted button colours, same in every
        // colour scheme (see DuoChip).
        Box(Modifier.size(36.dp).clip(CircleShape)
            .background(tint.copy(alpha = if (selected) 1f else .42f))
            .border(1.dp, tint.copy(alpha = .85f),
                CircleShape),
            contentAlignment = Alignment.Center) {
            DuoGlyph(glyph, Color.White, 19.dp)
        }
        // v60: page-edit tool labels translate here, at
        // the component, so every caller is covered.
        // v61 (Barney): long translations (hu
        // "Oldal hozzáadása"/"Eltávolítás", de
        // "Seite hinzufügen") were wider than the 56dp
        // button and clipped at both ends, off-centre
        // under the icon. Label now fills the button,
        // centres, and shrinks to fit one line;
        // ellipsis only as last resort.
        val shownLabel = tr(label)
        Text(shownLabel,
            color = if (danger) Color(0xFFFF8A80) else theme.onSheet,
            fontSize = editLabelFontSp(shownLabel).sp,
            textAlign = TextAlign.Center,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 1.dp),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            lineHeight = 12.sp, maxLines = 1,
            style = TextStyle(lineHeight = 12.sp,
                platformStyle = PlatformTextStyle(
                    includeFontPadding = false)))
    }
}

@Composable
fun HomeScreen(args: HomeScreenArgs) {
    val prefs = args.prefs; val apps = args.apps
    val dock = args.dock; val recents = args.recents
    val inner = args.inner; val landscape = args.landscape
    val sideDock = args.sideDock; val dockPosition = args.dockPosition
    val pinnedDock = args.pinnedDock
    val suggestedDockKeys = args.suggestedDockKeys
    val widgetHost = args.widgetHost
    val onSearch = args.onSearch; val onGoogleSearch = args.onGoogleSearch
    val onLongPressApp = args.onLongPressApp
    val onUserPageChanged = args.onUserPageChanged
    val onCustomiseDock = args.onCustomiseDock
    val onNewsSettings = args.onNewsSettings
    val onPageEditChanged = args.onPageEditChanged
    val searchOverlayOpen = args.searchOverlayOpen
    val onHiddenApps = args.onHiddenApps
    val onSettings = args.onSettings
    // v11 iOS-like page edit mode: long-press empty space (or a pinned
    // icon) enters it — jiggling icons, drag to reorder, Settings/Add/Done
    // toolbar. The old edit dialog is now behind the Settings button.
    var pageEdit by remember { mutableStateOf(false) }
    LaunchedEffect(pageEdit) {
        onPageEditChanged(pageEdit)
        // v64: page edit and Library edit never stack.
        if (pageEdit) LibraryUiState.editing = false
    }
    var addAppsOpen by remember { mutableStateOf(false) }
    var confirmRemovePage by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Logical pages: [Discover?] [user pages...] [App Library].
    // v8 book mode scrolls SLIDING-WINDOW spreads: Discover+Page1, Page1+Page2,
    // ... Library in the final spread. Barnabas disliked v7's Discover stuck
    // permanently on the left. Non-book mode is one logical page per swipe.
    // v10: book spreads only on the inner screen in LANDSCAPE — inner
    // portrait has not got the width, so it uses single pages + bottom dock.
    val dockRight = dockPosition != "left"
    val bookSpread = inner && landscape && prefs.bookMode
    // v32.1 (Barney 19:01): inner landscape full-screen is a
    // tablet layout; inner portrait follows the landscape style
    // (book pages scaled up, or full-screen rotated/rearranged).
    // v33 two layout systems: canonical (outer/book/inner
    // portrait with book landscape — same grid + placements,
    // portrait metrics adjusted for the huge screen) vs
    // full-inner (book OFF: independent 8x6 landscape, rotated
    // 6x8 portrait, separate placements).
    val layoutSystem = homeLayoutSystem(inner, landscape, prefs.bookMode,
        bottomDock = prefs.dockPosition == "bottom")
    val pageGridOverride = fullInnerGrid(layoutSystem,
        prefs.bottomDockGridSize, prefs.fullLandscapeGridSize,
        prefs.fullPortraitGridSize)
    val pageLayoutStyle = when (layoutSystem) {
        HomeLayoutSystem.FullLandscape -> PageLayoutStyle.Tablet
        HomeLayoutSystem.FullPortrait -> PageLayoutStyle.PortraitFull
        // v37 bottom-dock 5x5: canonical proportions.
        // v39: inner-portrait mirror of that 5x5 uses the
        // portrait-book metrics so it fills the huge screen
        // while placements inherit the outer screen's.
        HomeLayoutSystem.BottomDock ->
            if (inner && !landscape) PageLayoutStyle.PortraitBook
            else PageLayoutStyle.Canonical
        HomeLayoutSystem.Canonical ->
            if (inner && !landscape) PageLayoutStyle.PortraitBook
            else PageLayoutStyle.Canonical
    }
    val hasDiscoverPage = prefs.leftPageMode != "off"
    // Logical page codes: -2 = Discover, -1 = Library, >=0 = user page index.
    val logicalPages = remember(hasDiscoverPage, prefs.userPageCount) { buildList {
        if (hasDiscoverPage) add(-2)
        for (i in 0 until prefs.userPageCount) add(i)
        add(-1)
    } }
    val homeStartIndex = if (hasDiscoverPage) 1 else 0
    // v9 BOOK MODE = continuous strip, not a pager of spreads. Every
    // non-Library page is exactly half the screen wide; the Library is a
    // full screen wide at the end of the strip. Snap offsets (in half-page
    // units): 0,1,2,... = Discover+Page1, Page1+Page2, ... then the final
    // snap is the FULL-SCREEN Library (Barnabas: last page + Library half
    // should instead pull the Library up whole). Because it is one strip,
    // during a transition the same page visibly slides from the right half
    // to the left half — no jump cut between spreads. Halves are exactly
    // 50/50 of the screen; the dock rail overlays, it does not shrink a side.
    val nonLibraryPages = logicalPages.dropLast(1)
    val bookBlankHalf = nonLibraryPages.size < 2
    val unitsBeforeLibrary = nonLibraryPages.size + if (bookBlankHalf) 1 else 0
    val bookSpreadCount = maxOf(1, nonLibraryPages.size - 1) // snaps before Library
    val bookSnapUnits: List<Float> = remember(bookSpreadCount, unitsBeforeLibrary) {
        (0 until bookSpreadCount).map { it.toFloat() } + unitsBeforeLibrary.toFloat() }
    val bookSnapCount = bookSnapUnits.size
    // v13: restore the page the user was on (rotation/folding/process
    // restart all land back on the same logical page, not page 1).
    val restoredCode = prefs.lastLogicalPage.let {
        if (it in logicalPages) it else logicalPages.getOrNull(homeStartIndex) ?: 0 }
    val restoredSnap = when {
        restoredCode == -1 -> bookSnapCount - 1
        restoredCode == -2 -> 0
        else -> (nonLibraryPages.indexOf(restoredCode) - 1)
            .coerceIn(0, bookSpreadCount - 1)
    }
    val bookOffset = remember { Animatable(bookSnapUnits[restoredSnap]) }
    var bookSnapIndex by remember { mutableIntStateOf(restoredSnap) }
    val pageCount = logicalPages.size
    val pagerState = rememberPagerState(
        initialPage = logicalPages.indexOf(restoredCode).coerceAtLeast(0)) { pageCount }
    fun visibleLogical(): List<Int> = when {
        !bookSpread -> listOfNotNull(logicalPages.getOrNull(pagerState.currentPage))
        bookSnapIndex >= bookSnapCount - 1 -> listOf(-1)
        else -> nonLibraryPages.drop(bookSnapIndex).take(2)
    }
    // v191 (audit H10): Discover is "visible" for fetch
    // purposes only when it is the SETTLED page — pager
    // at rest on it, or on screen in the book spread.
    // Pager pre-composition beside Home (beyondViewport)
    // does NOT count: feeds and Discover WebViews gate
    // every fetch/load on this, so nothing Discover
    // loads on the launch path (the v30–v32 crash-loop
    // pattern). Widgets mode on -2 is not Discover.
    val discoverSettledVisible = hasDiscoverPage &&
        !leftSlotIsWidgetsPage(prefs.leftPageMode) &&
        visibleLogical().contains(-2) &&
        (bookSpread || !pagerState.isScrollInProgress)
    LaunchedEffect(discoverSettledVisible) {
        DiscoverVisibility.visible = discoverSettledVisible
    }
    /** Logical page code under a touch x (for gesture gating). */
    fun codeAt(xPx: Float, widthPx: Int): Int? = when {
        !bookSpread -> logicalPages.getOrNull(pagerState.currentPage)
        bookSnapIndex >= bookSnapCount - 1 -> -1
        else -> nonLibraryPages.getOrNull(bookSnapIndex + if (xPx < widthPx / 2f) 0 else 1)
    }
    fun snapIndexForUser(page: Int): Int {
        // v22: from prefs (already updated by addPage), not the
        // possibly-stale composed page lists.
        val li = page + if (hasDiscoverPage) 1 else 0
        val snaps = maxOf(1, prefs.userPageCount +
            (if (hasDiscoverPage) 1 else 0) - 1)
        return (li - 1).coerceIn(0, snaps - 1)
    }
    fun goToBookSnap(index: Int, animate: Boolean = true) {
        val i = index.coerceIn(0, bookSnapCount - 1)
        bookSnapIndex = i
        scope.launch {
            if (animate) bookOffset.animateTo(bookSnapUnits[i],
                tween(340, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            else bookOffset.snapTo(bookSnapUnits[i])
        }
    }
    fun goToUserPage(page: Int, animate: Boolean = true) {
        // v56: negative = widgets/Discover page (returning a
        // blocked widget drop there); land on the first spread.
        if (page < 0) {
            if (bookSpread) goToBookSnap(0, animate)
            else scope.launch {
                if (animate) pagerState.animateScrollToPage(0)
                else pagerState.scrollToPage(0) }
            return
        }
        if (bookSpread) goToBookSnap(snapIndexForUser(page), animate)
        else scope.launch {
            // v22: index from first principles, not logicalPages —
            // right after Add page, logicalPages is still the OLD
            // list (recomposition hasn't run), indexOf(newPage)
            // was -1 and the editor jumped to page 1 instead of
            // the new page.
            val li = page + if (hasDiscoverPage) 1 else 0
            if (animate) pagerState.animateScrollToPage(li) else pagerState.scrollToPage(li)
        }
    }
    fun goToLibrary(animate: Boolean = true) {
        if (bookSpread) goToBookSnap(bookSnapCount - 1, animate)
        else scope.launch {
            if (animate) pagerState.animateScrollToPage(pageCount - 1)
            else pagerState.scrollToPage(pageCount - 1) }
    }
    // v55: returning from hidden apps lands on the Library
    // immediately (no page-turn animation through home, and
    // no LibraryReset wiping the open category).
    LaunchedEffect(LibraryReturnRequest.pending) {
        if (LibraryReturnRequest.pending) {
            LibraryReturnRequest.pending = false
            goToLibrary(animate = false)
        }
    }
    var currentUserPage by remember { mutableIntStateOf(restoredCode.coerceAtLeast(0)) }
    /** v101 (Barney): leaving page edit removes pages
     *  left empty (at least one remains, clock page
     *  counts as occupied) and lands on the remapped
     *  current page. Every exit route uses this. */
    fun closePageEdit() {
        val wasEditing = pageEdit
        pageEdit = false; InteractionGuard.clearAll()
        if (wasEditing) {
            val landing = prefs.removeEmptyPages(currentUserPage)
            currentUserPage = landing
            goToUserPage(landing, animate = false)
        }
    }
    // ---- v14 central icon-drop resolution (page / dock / library) ----
    // Every drag source reports (app, source, sourcePage, root centre,
    // distance moved); this decides: dock (add/reorder, auto-extend to
    // max 5), page grid cell (free placement, swap on occupied), screen
    // edge (adjacent page), no-move (menu), otherwise cancel/restore.
    val dropDensity = LocalDensity.current
    val dropScreenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    // v38.1: drop resolution extracted (HomeDrop.kt).
    fun handleIconDrop(app: AppEntry, source: DragSource, sourcePage: Int,
                       center: Offset, movedPx: Float): DropResult =
        handleHomeIconDrop(prefs, apps, pinnedDock, context,
            dropDensity, dropScreenWidthDp,
            { currentUserPage }, { goToUserPage(it) },
            app, source, sourcePage, center, movedPx)
    // Library drag: pickup in the library, drag towards the left edge
    // and the launcher turns to the home page under the ghost, ready to
    // drop on a cell (or the dock). Ghost is root-level throughout.
    var libraryDragNavigated by remember { mutableStateOf(false) }
    fun onLibraryDragMove(center: Offset) {
        val widthPx = with(dropDensity) { dropScreenWidthDp.dp.toPx() }
        if (!libraryDragNavigated && visibleLogical().contains(-1) &&
            center.x < widthPx * 0.35f) {
            libraryDragNavigated = true
            // v48 (Barney): jump to the page nearest the
            // Library (last user page), not wherever the
            // user happened to come from.
            goToUserPage(nearestPageToLibrary(prefs.userPageCount))
        }
    }
    // v10 fused library search: state lives here because the trigger is the
    // dock system-search icon itself (see FusedLibrarySearch below), while
    // the query drives AppLibraryPage results. No separate round button on
    // the Library page, and no reserved cutout — the bar overlays the tiles.
    // v23 (Barney): slide a dragged icon to the very screen edge
    // and hold — the page auto-turns under the ghost (repeat while
    // held). Guards so it never fights dock aiming: dock-source
    // drags excluded, centre inside the dock rect excluded, and a
    // 500ms dwell at the edge is required (passing through the
    // edge zone on the way to the dock does nothing).
    var edgeToken by remember { mutableIntStateOf(0) }
    var edgeDir by remember { mutableIntStateOf(0) }
    /** v56 widget landing on the destination page, from the
     *  ghost's root position against that page's grid. */
    fun updateWidgetLanding() {
        if (!WidgetDragState.active) return
        // v58 (Barney): book style — dragging over the OTHER
        // visible page targets that page's grid directly, no
        // edge-dwell page turn needed. Strict bounds so the
        // centre divide/dock never steals the landing.
        val c = WidgetDragState.centerPx
        val visibleHit = DropZones.grids.values.firstOrNull { g ->
            g.page in DropZones.visiblePages &&
                c.x in g.left..(g.left + g.cellW * g.columns) &&
                c.y in g.top..(g.top + g.cellH * g.rows) }
        if (visibleHit != null && visibleHit.page != WidgetDragState.page)
            WidgetDragState.page = visibleHit.page
        val dest = WidgetDragState.page
        val grid = DropZones.grids[dest]
        val columns = grid?.columns ?: WidgetDragState.gridCols
        val rows = grid?.rows ?: WidgetDragState.gridRows
        val isClock = WidgetDragState.widgetId ==
            WidgetDragState.CLOCK_ID
        val cell = if (grid != null &&
            grid.left > -dropScreenWidthDp * 3 &&
            grid.left < dropScreenWidthDp * 4)
            // v60: ghost top-left sits one pad (6% cell)
            // inside its cell origin; subtract it so the
            // landing span aligns under the ghost exactly.
            widgetLandingCell(
                WidgetDragState.topLeftPx.x - grid.cellW *
                    if (isClock) 0.045f else 0.06f,
                WidgetDragState.topLeftPx.y -
                    if (isClock) grid.cellW * 0.045f
                    else grid.padVPx,
                grid.left, grid.top, grid.cellW, grid.cellH,
                columns, rows,
                WidgetDragState.cols, WidgetDragState.rows)
            else WidgetDragState.col to WidgetDragState.row
        val col = if (isClock) 0 else cell.first
        // v103: ONE plan for validity + live preview +
        // drop. Valid when the span is clear or every
        // blocker (icon, widget, clock) can be pushed;
        // pushed objects glide to the plan's cells
        // before the drop, and the drop applies this
        // exact plan. Blocked = red, cancels home.
        val plan = planPush(prefs.pinnedApps,
            prefs.pushWidgets(dest, columns, rows), dest,
            columns, rows, col, cell.second,
            WidgetDragState.cols, WidgetDragState.rows,
            exceptWidgetId = WidgetDragState.widgetId)
        val valid = plan != null
        PushPreviewState.publish(dest,
            if (valid) plan else null)
        if (WidgetDragState.col != col ||
            WidgetDragState.row != cell.second ||
            WidgetDragState.valid != valid ||
            WidgetDragState.landingPage != dest)
            WidgetDragState.updateLanding(dest, col,
                cell.second, valid)
    }
    /** v103: icon/folder drag push preview — hovering
     *  a widget/clock shows it gliding to its pushed
     *  rect; hovering an icon shows the swap occupant
     *  gliding to the dragged icon's vacated cell.
     *  Same planner as the drop. */
    fun updateIconPushPreview() {
        val hover = DropZones.hoverCell
        val key = IconDragGhost.sourceKey
        if (hover == null || key == null ||
            DropZones.hoverDock) {
            PushPreviewState.clear(); return }
        val (dest, cell) = hover
        val grid = DropZones.grids[dest]
        if (grid == null) {
            PushPreviewState.clear(); return }
        val plan = planPush(prefs.pinnedApps,
            prefs.pushWidgets(dest, grid.columns, grid.rows),
            dest, grid.columns, grid.rows,
            cell.first, cell.second, 1, 1, exceptKey = key)
        if (plan != null && plan.widgetMoves.isNotEmpty()) {
            PushPreviewState.publish(dest, plan); return }
        // v104 (Barney: folder creation lost to the
        // dodge): ghost centre in the middle of an
        // occupied cell is a FOLDER drop — occupant
        // stays put as the target, no dodge preview,
        // so the user can aim at it. Nearer the edge
        // the swap preview below dodges as before.
        val centre = IconDragGhost.centerPx
        val cellCx = grid.left + (cell.first + 0.5f) * grid.cellW
        val cellCy = grid.top + (cell.second + 0.5f) * grid.cellH
        val occupantKeyNow = prefs.occupantKey(dest,
            cell.first, cell.second, grid.columns,
            grid.rows, key)
        if (occupantKeyNow != null && folderCentreDrop(
                (centre.x - cellCx) / grid.cellW,
                (centre.y - cellCy) / grid.cellH)) {
            PushPreviewState.clear(); return }
        // Icon-on-icon: preview the swap (occupant takes
        // the dragged icon's origin cell on this page).
        val dragged = prefs.pinnedApps.firstOrNull {
            it.key == key }
        val occupant = prefs.pinnedApps.firstOrNull {
            it.page == dest && it.key != key &&
                it.col.coerceIn(0, grid.columns - 1) ==
                    cell.first &&
                it.row.coerceIn(0, grid.rows - 1) ==
                    cell.second }
        if (occupant != null && dragged != null &&
            dragged.page == dest && dragged.col >= 0 &&
            dragged.row >= 0)
            PushPreviewState.publish(dest, PushPlan(
                mapOf(occupant.key to
                    (dragged.col.coerceIn(0, grid.columns - 1) to
                        dragged.row.coerceIn(0,
                            grid.rows - 1))),
                emptyMap()))
        else PushPreviewState.clear()
    }
    fun onDragEdgeMove(center: Offset, widget: Boolean = false) {
        val widthPx = with(dropDensity) { dropScreenWidthDp.dp.toPx() }
        val edgePx = with(dropDensity) { 30.dp.toPx() }
        val dir = when {
            DropZones.inDock(center) -> 0
            center.x < edgePx -> -1
            center.x > widthPx - edgePx -> 1
            else -> 0
        }
        if (dir == 0) { edgeDir = 0; edgeToken++; return }
        if (dir == edgeDir) return // already dwelling; jitter must
        // not keep resetting the dwell timer
        edgeDir = dir
        val token = ++edgeToken
        scope.launch {
            delay(500)
            // Still dragging, still dwelling at the same edge?
            // Same 500ms dwell / 700ms repeat as icons (v23).
            while (token == edgeToken &&
                if (widget) WidgetDragState.active
                else IconDragGhost.active) {
                val c = if (widget) WidgetDragState.centerPx
                    else IconDragGhost.centerPx
                val stillDir = when {
                    DropZones.inDock(c) -> 0
                    c.x < edgePx -> -1
                    c.x > widthPx - edgePx -> 1
                    else -> 0
                }
                if (stillDir != dir) break
                val target = if (widget)
                    widgetEdgeTarget(WidgetDragState.page, dir,
                        prefs.userPageCount,
                        leftSlotIsWidgetsPage(
                            prefs.leftPageMode))
                    else (currentUserPage + dir).takeIf {
                        it in 0 until prefs.userPageCount }
                if (target == null) break
                Haptics.pageSnap()
                if (widget) WidgetDragState.page = target
                goToUserPage(target)
                if (widget) {
                    // Landing once the destination grid has
                    // settled under the ghost, then keep
                    // dwelling for multi-page drags.
                    delay(380); updateWidgetLanding(); delay(320)
                } else delay(700)
            }
        }
    }
    // v15: root drag session resolves drops + library navigation here.
    // v56: widget sessions share the icon edge-dwell exactly.
    SideEffect {
        // v202 Item U: the Widgets page counts as
        // a visible drag target (dragVisiblePages)
        // — the >= 0 filter made it untargetable.
        DropZones.visiblePages = dragVisiblePages(
            visibleLogical(), prefs.leftPageMode)
        IconDragGhost.dropHandler = { a, src, pg, c, m -> handleIconDrop(a, src, pg, c, m) }
        IconDragGhost.moveHandler = { c ->
            updateIconPushPreview()
            if (IconDragGhost.source == DragSource.Library) onLibraryDragMove(c)
            if (IconDragGhost.source != DragSource.Dock) onDragEdgeMove(c) }
        WidgetDragState.moveHandler = { c ->
            onDragEdgeMove(c, widget = true)
            updateWidgetLanding() }
    }
    var librarySearchExpanded by remember { mutableStateOf(false) }
    var libraryQuery by remember { mutableStateOf("") }
    // v14 home gesture audit (home surfaces): page edit, add-apps,
    // library search, widget picker/edit close; pager returns to the
    // main home page (user page 0), like every launcher's home press.
    LaunchedEffect(HomeResetRequest.counter) {
        if (homeResetShouldRun(HomeResetRequest.counter,
                HomeResetRequest.handledCounter)) {
            HomeResetRequest.handledCounter =
                HomeResetRequest.counter
            if (pageEdit) closePageEdit()
            pageEdit = false; addAppsOpen = false
            librarySearchExpanded = false; libraryQuery = ""
            DiscoverReset.tick++; LibraryReset.tick++
            InteractionGuard.clearAll()
            goToUserPage(0)
        }
    }
    // v23 (Barney): page-edit scrolling ignores Discover and the
    // App Library — they are not pages. Pager: settling on either
    // while editing bounces back to the current user page (the
    // widgets left page still counts as a page). Book strip drag
    // is clamped to user-page spreads below.
    LaunchedEffect(pagerState.settledPage, pageEdit) {
        if (pageEdit && !bookSpread) {
            val code = logicalPages.getOrNull(pagerState.settledPage)
            if (code == -1 || (code == -2 &&
                    !leftSlotIsWidgetsPage(prefs.leftPageMode)))
                goToUserPage(currentUserPage)
        }
    }
    LaunchedEffect(libraryQuery) {
        if (libraryQuery.trim().length >= 3) {
            delay(900)
            learnFromSearchQuery(prefs, libraryQuery)
        }
    }
    val onLibraryPage = visibleLogical().contains(-1)
    // v32.1: colour transition starts when the pager TARGETS
    // the Library (same timing as book drag), not after settling.
    val libraryColourTarget = onLibraryPage ||
        (!bookSpread && logicalPages.getOrNull(pagerState.targetPage) == -1)
    // v29 (Barney): Library search button matches the Sort
    // button colour, and the Global<->Library colour change is
    // a smooth transition, not a snap. One animated colour in
    // HomeScreen feeds both pills (they swap composition).
    val searchDotColour by animateColorAsState(
        if (libraryColourTarget)
            bookTint("Sort")
        else LocalDuoTheme.current.accent,
        animationSpec = tween(450), label = "searchDotColour")
    LaunchedEffect(onLibraryPage) {
        if (!onLibraryPage) {
            librarySearchExpanded = false; libraryQuery = ""
            LibraryReset.tick++
        }
    }
    // v41 (Barney): capsule pancakes on the App Library
    // (it covers the Sort button). Target timing, like
    // the colour transition, so it squashes away as the
    // Library arrives and springs back as he leaves.
    LaunchedEffect(libraryColourTarget) {
        IslandState.libraryForeground.value =
            libraryColourTarget
    }
    DisposableEffect(Unit) {
        onDispose {
            IslandState.libraryForeground.value = false
            IslandState.searchForeground.value = false }
    }
    // v47: capsule pancakes while search is open (it sat
    // over the search card in the Pixel screenshots).
    LaunchedEffect(searchOverlayOpen, librarySearchExpanded) {
        IslandState.searchForeground.value =
            searchOverlayOpen || librarySearchExpanded
    }
    var snapHapticArmed by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState.currentPage, bookSnapIndex) {
        InteractionGuard.clearDragging()
        // v16 page-snap tick (not on first composition / restore).
        if (snapHapticArmed) Haptics.pageSnap() else snapHapticArmed = true
    }
    LaunchedEffect(pagerState.currentPage, bookSnapIndex, bookSpread, prefs.userPageCount, hasDiscoverPage) {
        // v12 book indicator fix: firstOrNull made Discover+Page1 and
        // Page1+Page2 both report page 1 (indicator never moved). The
        // current page is the LAST user page in the spread — the page
        // just turned to.
        visibleLogical().lastOrNull { it >= 0 }?.let {
            currentUserPage = it; onUserPageChanged(it)
        }
        // Persist the anchor page (last page of a book spread) so a
        // rotate/fold returns to exactly this page.
        visibleLogical().lastOrNull()?.let { prefs.updateLastLogicalPage(it) }
    }
    // v13: rotating/folding (book on/off) or toggling Discover re-lands
    // on the SAME logical page the user was viewing — previously this
    // always jumped back to page 1, which Barnabas reported on v12.
    LaunchedEffect(bookSpread, hasDiscoverPage) {
        val code = prefs.lastLogicalPage.let {
            if (it in logicalPages) it else logicalPages.getOrNull(homeStartIndex) ?: 0 }
        if (bookSpread) goToBookSnap(when {
            code == -1 -> bookSnapCount - 1
            code == -2 -> 0
            else -> snapIndexForUser(code)
        }, animate = false)
        else pagerState.scrollToPage(logicalPages.indexOf(code).coerceAtLeast(0))
    }
    // Page count changed under us: keep the strip inside its snaps.
    LaunchedEffect(bookSnapCount, unitsBeforeLibrary) {
        if (bookSnapIndex > bookSnapCount - 1) goToBookSnap(bookSnapCount - 1, animate = false)
        else if (bookOffset.value > unitsBeforeLibrary) bookOffset.snapTo(bookSnapUnits[bookSnapIndex])
    }

    // v38.1: widget flow extracted (HomeWidgetFlow.kt) —
    // HomeScreen was 306 registers and ART rejected it.
    val widgetFlow = rememberHomeWidgetFlow(prefs, widgetHost,
        { currentUserPage }, { goToUserPage(it) })
    // v48 (Barney): icon/widget added to the next page ->
    // jump there. Only from a visible source page, and
    // never for startup migration in the first moments.
    val homeStartedAt = remember { System.currentTimeMillis() }
    LaunchedEffect(prefs.overflowJumpTick) {
        if (prefs.overflowJumpTick > 0 &&
            System.currentTimeMillis() - homeStartedAt > 1500L &&
            overflowJumpAllowed(prefs.overflowJumpSource,
                prefs.overflowJumpTarget, visibleLogical())) {
            delay(90)
            goToUserPage(prefs.overflowJumpTarget)
        }
    }

    var screenWidthPx by remember { mutableIntStateOf(1) }
    var screenHeightPx by remember { mutableIntStateOf(1) }
    var showGesturePrompt by remember { mutableStateOf(false) }
    var lastGestureToast by remember { mutableLongStateOf(0L) }

    // v4 fix: v3 fell back to opening launcher Settings when the accessibility
    // service was off, so every pull-down landed in settings — exactly what
    // Barnabas reported. Now: one-time in-launcher prompt with an Enable
    // button, then a brief toast. A swipe NEVER opens launcher settings.
    fun needAccessibility() {
        if (!prefs.gesturePromptShown) {
            prefs.setGesturePromptShown()
            showGesturePrompt = true
        } else {
            val now = System.currentTimeMillis()
            if (now - lastGestureToast > 4000) {
                lastGestureToast = now
                Toast.makeText(context,
                    tr("Enable \u201cBoo(k) gestures\u201d in Accessibility for pull-down notifications / quick settings"),
                    Toast.LENGTH_LONG).show()
            }
        }
    }
    fun doSwipeDown(startX: Float) { when (prefs.swipeDown) {
        "none", "off" -> { }
        "search" -> onSearch()
        // v23 swipe-down options (Barney): notifications only /
        // quick settings only / One UI split (70/30 or 50/50).
        "quicksettings" -> if (!GestureAccessibilityService.expandQuickSettings()) needAccessibility()
        "notificationsOnly" ->
            if (!GestureAccessibilityService.expandNotifications()) needAccessibility()
        else -> {
            val splitAt = if (prefs.swipeDown == "split5050") 0.50f else 0.70f
            val onRight = startX > screenWidthPx * splitAt
            val ok = if (onRight) GestureAccessibilityService.expandQuickSettings()
                     else GestureAccessibilityService.expandNotifications()
            if (!ok) needAccessibility()
        }
    } }
    fun doSwipeUp() { when (prefs.swipeUp) {
        "none", "off" -> { }
        "gemini" -> openAiAssistant(context, prefs.aiAssistant)
        "search" -> onSearch()
        else -> goToLibrary()
    } }
    fun doDoubleTap() { when (prefs.doubleTap) {
        "lock" -> if (!GestureAccessibilityService.lockScreen()) needAccessibility()
        "search" -> onSearch()
        "notifications" -> if (!GestureAccessibilityService.expandNotifications()) needAccessibility()
        else -> {}
    } }

    // Content padding so pages clear the side rail.
    val railPad = if (sideDock) 92.dp else 0.dp
    val startPad = if (sideDock && !dockRight) railPad else 0.dp
    val endPad = if (sideDock && dockRight) railPad else 0.dp
    // v32.1 (Barney: icons higher + uniform on all screens/
    // pages): ONE fixed 14dp top inset below the status bar.
    // The old measured dock-top estimate sat far too low on
    // inner portrait and moved with dock size/screen.
    val statusBarDp = with(LocalDensity.current) {
        WindowInsets.statusBars.getTop(this).toDp().value }
    val navBarDp = with(LocalDensity.current) {
        WindowInsets.navigationBars.getBottom(this).toDp().value }
    val densityNow = LocalDensity.current
    // v34 (Barney): icon grid top aligned to the App Library
    // category FRAME top (below its title) — see
    // LIBRARY_FRAME_TOP_DP. v37 (Barney): on the OUTER screen
    // with a side dock, grid + Library frame instead align
    // with the top of the FULL (5-icon) dock, like inner.
    // Inner layouts are great and untouched; bottom dock
    // keeps the v34 line.
    // v39 (Barney: outer grid too low): measure the actual
    // content box the rail sits in (status/nav excluded).
    // screenHeightPx comes from onSizeChanged AFTER the
    // status/nav padding modifiers below, so it is exactly
    // that box; first frame falls back to config minus bars.
    val contentHeightDp = if (screenHeightPx > 1)
        with(densityNow) { screenHeightPx.toDp().value }
        else LocalConfiguration.current.screenHeightDp -
            statusBarDp - navBarDp
    val outerDockTopDp = if (!inner && sideDock)
        outerDockTopInsetDp(contentHeightDp)
        else LIBRARY_FRAME_TOP_DP
    val pageTopInsetDp = if (pageEdit) 0f else outerDockTopDp
    // v88: record exact frame for taskbar alignment.
    val frameCfg = LocalConfiguration.current
    LaunchedEffect(statusBarDp, navBarDp,
        frameCfg.screenWidthDp, frameCfg.screenHeightDp) {
        prefs.recordDockFrame(statusBarDp, navBarDp,
            frameCfg.screenWidthDp,
            frameCfg.screenHeightDp) }
    // v135: mandatory system-gesture insets beyond
    // the status/nav padding this box already has.
    val mandatoryTopDp = with(densityNow) {
        WindowInsets.mandatorySystemGestures
            .getTop(this).toDp().value }
    val mandatoryBottomDp = with(densityNow) {
        WindowInsets.mandatorySystemGestures
            .getBottom(this).toDp().value }
    val pullZones = PullReservedZones(
        statusGuardDp = maxOf(8f,
            mandatoryTopDp - statusBarDp),
        mandatoryBottomDp = (mandatoryBottomDp - navBarDp)
            .coerceAtLeast(0f))
    Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
        .onSizeChanged { screenWidthPx = it.width.coerceAtLeast(1); screenHeightPx = it.height.coerceAtLeast(1) }
        .homeEditTapOutside(pageEdit, currentUserPage, sideDock) {
            closePageEdit() }
        .homePullGestures(prefs, bookSpread, sideDock, dockRight,
            pullZones,
            bookSnapIndex, pagerState.currentPage, hasDiscoverPage,
            pageEdit, { screenWidthPx }, { screenHeightPx },
            { x, w -> codeAt(x, w) }, { pageEdit = true },
            { doSwipeDown(it) }, { doSwipeUp() }, { doDoubleTap() })
        // v64: pinch on the Library enters Library edit
        // (its own detector), not page edit.
        .homePinchEdit(prefs.editGesture, pageEdit) {
            if (-1 !in visibleLogical()) pageEdit = true }) {
        HomePagesArea(HomePagesDeps(
            prefs = prefs, apps = apps, dock = dock, recents = recents,
            inner = inner, bookSpread = bookSpread,
            sideDock = sideDock, dockRight = dockRight,
            suggestedDockKeys = suggestedDockKeys,
            widgetHost = widgetHost, pageEdit = pageEdit,
            onPageEditChange = { pageEdit = it },
            currentUserPage = currentUserPage,
            goToUserPage = { goToUserPage(it) },
            handleIconDrop = { a, src, pg, c, m ->
                handleIconDrop(a, src, pg, c, m) },
            onLongPressApp = onLongPressApp, onSettings = onSettings,
            onNewsSettings = onNewsSettings, onHiddenApps = onHiddenApps,
            onCustomiseDock = onCustomiseDock, onSearch = onSearch,
            onGoogleSearch = onGoogleSearch,
            searchOverlayOpen = searchOverlayOpen,
            onLibraryPage = onLibraryPage,
            searchDotColour = searchDotColour,
            librarySearchExpanded = librarySearchExpanded,
            libraryQuery = libraryQuery,
            onLibrarySearchExpandedChange = { librarySearchExpanded = it },
            onLibraryQueryChange = { libraryQuery = it },
            onLibraryDragStart = { libraryDragNavigated = false
                librarySearchExpanded = false; libraryQuery = "" },
            onLibraryDragMove = { onLibraryDragMove(it) },
            startAddWidgetOwn = { widgetFlow.startAddWidgetOwn(it) },
            pageTopInsetDp = pageTopInsetDp,
            outerDockTopDp = outerDockTopDp,
            pageLayoutStyle = pageLayoutStyle,
            pageGridOverride = pageGridOverride,
            railPad = railPad, startPad = startPad, endPad = endPad,
            logicalPages = logicalPages,
            nonLibraryPages = nonLibraryPages,
            unitsBeforeLibrary = unitsBeforeLibrary,
            bookSnapUnits = bookSnapUnits, bookSnapCount = bookSnapCount,
            bookSpreadCount = bookSpreadCount,
            hasDiscoverPage = hasDiscoverPage,
            bookOffset = bookOffset, bookSnapIndex = bookSnapIndex,
            onBookSnapIndexChange = { bookSnapIndex = it },
            goToBookSnap = { goToBookSnap(it) },
            pagerState = pagerState, scope = scope,
            visibleLogical = { visibleLogical() }))
    }
    // v202 Item U: the edit session's context
    // page — the Widgets page while it is the
    // one being edited (editContextPage).
    val editPage = editContextPage(pageEdit,
        visibleLogical(), prefs.leftPageMode,
        currentUserPage)
    HomeEditToolbars(prefs, layoutSystem,
        visible = pageEdit && FolderUi.openId == null,
        sideDock = sideDock, dockRight = dockRight,
        dockInsetDp = if (sideDock && landscape) 136f else 10f,
        currentUserPage = currentUserPage,
        editPage = editPage,
        visibleLogical = { visibleLogical() },
        onAddApps = { addAppsOpen = true },
        onAddWidget = { widgetFlow.startAddWidgetOwn(it) },
        onDone = { closePageEdit() },
        onSettings = onSettings, onCustomiseDock = onCustomiseDock,
        onAddPage = {
            // v22: jump to the new page in the editor (one
            // frame's delay lets page lists recompose first).
            val np = prefs.addPage()
            scope.launch { delay(60); goToUserPage(np) } },
        onRemovePage = {
            // v137: confirm + snapshot before the
            // destructive page delete.
            if (prefs.pageIsEmpty(currentUserPage) &&
                prefs.userPageCount > 1)
                confirmRemovePage = true
            else Toast.makeText(context,
                tr("Only empty pages can be removed \u2014 unpin its apps/widgets first."),
                Toast.LENGTH_SHORT).show() })
    // v202 Item U: the Apps dialog adds to the
    // page being edited (the Widgets page
    // included), not a stale user page.
    if (addAppsOpen) AddAppsDialog(prefs, apps, editPage) { addAppsOpen = false }
    if (confirmRemovePage) AlertDialog(
        onDismissRequest = { confirmRemovePage = false },
        title = { Text(tr("Remove this page?")) },
        text = { Text(tr("This page is empty. Later pages move up. A snapshot is saved first, so you can undo this in Settings › Intent Engine › Your data.")) },
        confirmButton = {
            Button(onClick = {
                confirmRemovePage = false
                snapshotBefore(context,
                    "Before page delete",
                    setOf(ResetUnit.HOME_LAYOUT),
                    includeWidgets = true)
                if (prefs.removePage(currentUserPage))
                    goToUserPage(currentUserPage
                        .coerceAtMost(
                            prefs.userPageCount - 1),
                        animate = false)
            }) { Text(tr("Remove page")) } },
        dismissButton = {
            TextButton(onClick = {
                confirmRemovePage = false }) {
                Text(tr("Cancel")) } })
    // v137: Undo pill after a reset/restore restart,
    // above the dock, never covering search.
    Box(Modifier.fillMaxSize()
            .padding(bottom = (118f +
                postureSafeBottomInsetDp(
                    rememberFoldPosture(),
                    prefs.foldPostureAvoid,
                    LocalConfiguration.current
                        .screenHeightDp.toFloat())).dp),
        contentAlignment = Alignment.BottomCenter) {
        SafetyUndoPill() }
    BackHandler(enabled = pageEdit) { closePageEdit() }
    // v13 back audit: on App Library / Discover, back returns to the
    // previous home page (animated page turn). It previously did nothing
    // because the root handler swallowed it. Category/search inside the
    // Library close first (their handlers are composed after this one),
    // edit mode and widget resize have their own handlers, settings
    // sub-pages go back to the list (single pane) or home (two-pane),
    // and search overlay dismisses itself.
    val onSidePage = visibleLogical().any { it < 0 }
    BackHandler(enabled = onSidePage && !pageEdit) {
        // v36 (Barney): on Discover scrolled down, back scrolls
        // to the top first; only at the top does back go home.
        if (-2 in visibleLogical() && DiscoverReset.scrolled) {
            DiscoverReset.topTick++
        } else {
            DiscoverReset.tick++; LibraryReset.tick++
            goToUserPage(currentUserPage)
        }
    }
    widgetFlow.pickerPage?.let { pg ->
        WidgetPickerDialog(
            onPick = { info -> widgetFlow.pickWidgetProvider(info) },
            onPickSuggested = {
                widgetFlow.pickerPage = null
                prefs.addSuggestedWidget(pg) },
            onSystemPicker = { widgetFlow.pickerPage = null; widgetFlow.startAddWidget(pg) },
            onDismiss = { widgetFlow.pickerPage = null })
    }
    if (showGesturePrompt) {
        AlertDialog(onDismissRequest = { showGesturePrompt = false }, containerColor = LocalDuoTheme.current.sheetSolid,
            titleContentColor = LocalDuoTheme.current.onSheet, textContentColor = LocalDuoTheme.current.onSheet,
            title = { Text(tr("Enable pull-down gestures")) },
            text = { Text(tr("Android only lets a launcher open notifications / quick settings ") +
                tr("(and double-tap lock) through an accessibility service. Enable \u201cBoo(k) gestures\u201d once and pull-down will work One UI style: left 70% notifications, right 30% quick settings. The service does not read screen content.")) },
            confirmButton = {
                Button(onClick = {
                    showGesturePrompt = false
                    try { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                    catch (e: Exception) { }
                }, shape = RoundedCornerShape(50)) { Text(tr("Enable in Accessibility")) }
            },
            dismissButton = { TextButton(onClick = { showGesturePrompt = false }) { Text(tr("Not now")) } })
    }
}

@Composable
fun HomePage(prefs: Prefs, apps: List<AppEntry>, inner: Boolean, bookSpread: Boolean,
             pageIndex: Int, widgetHost: AppWidgetHost, onLongPressApp: (AppEntry) -> Unit,
             onClockSettings: () -> Unit = {},
             editMode: Boolean = false, onEnterEditMode: () -> Unit = {},
             onMoveToPage: (Int) -> Unit = {}, onAddWidget: () -> Unit = {},
             onWidgetResize: () -> Unit = {}, bottomReserveDp: Float = 28f,
             topInsetDp: Float = 0f,
             layoutStyle: PageLayoutStyle = PageLayoutStyle.Canonical,
             gridOverride: Pair<Int, Int>? = null,
             onIconDrop: (AppEntry, DragSource, Int, Offset, Float) -> DropResult =
                 { _, _, _, _, _ -> DropResult.Cancelled }) {
    UserPageContent(prefs, apps, pageIndex, widgetHost, onLongPressApp, editMode,
        onEnterEditMode, onMoveToPage, onAddWidget, onWidgetResize, bottomReserveDp, onIconDrop,
        onClockSettings, topInsetDp, layoutStyle, gridOverride)
}

@Composable
fun BookLeftPanel(prefs: Prefs, apps: List<AppEntry>, onClockSettings: () -> Unit = {}) {
    if (prefs.discoverLeftPage) DiscoverPage(prefs)
    else Column(Modifier.fillMaxSize().padding(20.dp)) {
        if (prefs.showClock) {
            ClockWidget(prefs, onLongPress = onClockSettings)
            Spacer(Modifier.height(20.dp))
        }
        Text(tr("Categories"), color = LocalDuoTheme.current.homeText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        prefs.allCategoryNames().forEach { cat ->
            val count = apps.count { it.category == cat }
            if (count > 0) Text(
                (if (cat in Categories.all) tr(cat) else cat) +
                    "  ·  $count",
                color = LocalDuoTheme.current.homeDim, fontSize = 15.sp,
                modifier = Modifier.padding(vertical = 5.dp))
        }
    }
}

/**
 * v15 canonical page (see PageMetrics): one logical page, uniformly
 * scaled to fit the viewport and centred — identical ratios for grid,
 * icons, labels, clock and widgets on cover/inner, portrait/landscape,
 * book/full. The grid box is EXACTLY columns x rows cells; edit guides
 * are drawn from the same geometry the icons occupy, and the whole
 * page sits inside the viewport minus the dock/search reserve, so the
 * grid can never run under the dock or search pill (v14 guessed the
 * header height and subtracted a fixed 108dp, which misaligned the
 * guides and overlapped furniture on several surfaces).
 */
@Composable
fun UserPageContent(prefs: Prefs, apps: List<AppEntry>, pageIndex: Int,
                    widgetHost: AppWidgetHost, onLongPressApp: (AppEntry) -> Unit,
                    editMode: Boolean = false, onEnterEditMode: () -> Unit = {},
                    onMoveToPage: (Int) -> Unit = {}, onAddWidget: () -> Unit = {},
                    onWidgetResize: () -> Unit = {}, bottomReserveDp: Float = 28f,
                    onIconDrop: (AppEntry, DragSource, Int, Offset, Float) -> DropResult =
                        { _, _, _, _, _ -> DropResult.Cancelled },
                    onClockSettings: () -> Unit = {},
                    topInsetDp: Float = 0f,
                    layoutStyle: PageLayoutStyle = PageLayoutStyle.Canonical,
                    gridOverride: Pair<Int, Int>? = null) {
    val byKey = remember(apps) { apps.associateBy { appKey(it) } }
    val pinned = remember(prefs.pinnedApps, pageIndex) {
        prefs.pinnedApps.filter { it.page == pageIndex } }
    val widgets = remember(prefs.placedWidgets, pageIndex) {
        prefs.placedWidgets.filter { it.page == pageIndex } }
    BoxWithConstraints(Modifier.fillMaxSize()
        .padding(top = if (editMode) 0.dp else topInsetDp.dp,
            bottom = bottomReserveDp.dp)) {
        // v33: full-inner system has its own fixed grid
        // (8x6 landscape / 6x8 portrait); canonical uses the
        // grid-size setting everywhere.
        val (columns, rows) = remember(prefs.gridSize, gridOverride) {
            gridOverride ?: canonicalGrid(prefs.gridSize) }
        // v24: the clock takes space FROM the grid (whole top
        // rows, see Prefs.clockReservedRows) instead of a header
        // band pushing icons down — home and added pages now have
        // identical geometry/bottom padding. Only the widgets
        // page keeps a title header.
        val hasHeader = pageIndex == -2
        val clockRows = prefs.clockReservedRows(pageIndex)
        // v54 movable clock block position on this page.
        val clockRowHere = if (clockRows > 0)
            prefs.clockRow.coerceIn(0, (rows - 2).coerceAtLeast(0)) else 0
        val metrics = remember(maxWidth, maxHeight, columns, rows,
            hasHeader, prefs.showLabels, pageIndex, layoutStyle) {
            pageMetrics(maxWidth.value, maxHeight.value, columns, rows,
                hasHeader, prefs.showLabels, style = layoutStyle) }
        LaunchedEffect(pageIndex, columns, rows, prefs.pinnedApps,
            prefs.placedWidgets, clockRows, prefs.clockPage,
            prefs.clockRow) {
            prefs.ensurePlaced(pageIndex, columns, rows)
        }
        DisposableEffect(pageIndex) {
            onDispose { DropZones.grids.remove(pageIndex) } }
        val cellWDp = metrics.cellWidthDp
        val cellHDp = metrics.cellHeightDp
        val density = LocalDensity.current
        var dragWasEdit by remember(pageIndex) { mutableStateOf(false) }
        val theme = LocalDuoTheme.current
        // v28: page TOP-anchored at the dock-frame top inset
        // (topInsetDp, measured in HomeScreen) so clock/grid top
        // is exactly level with the dock top frame on all
        // screens (Barney). v27 meant to do this but flipped the
        // bottom dock to the top of the screen instead.
        // v29 (Barney): in page edit the grid/preview sits
        // CENTRED in the edit frame, not top-anchored.
        // v37 (Barney): edit grid centred H AND V in the
        // frame. Centring the PAGE box left the grid high:
        // pageHeight includes the 0.38-cell bottom pad below
        // the grid (and any header above it). Shift by half
        // the asymmetry so the GRID itself is centred.
        val editGridShiftDp = if (!editMode) 0f else
            ((metrics.pageHeightDp - metrics.headerHeightDp -
                metrics.headerGapDp - rows * cellHDp) -
             (metrics.topPadDp + metrics.headerHeightDp +
                metrics.headerGapDp)) / 2f
        Box(Modifier.align(if (editMode) Alignment.Center
                           else Alignment.TopCenter)
            .offset(y = editGridShiftDp.dp)
            .width(metrics.pageWidthDp.dp).height(metrics.pageHeightDp.dp)) {
            Column(Modifier.fillMaxSize().padding(
                start = metrics.sidePadDp.dp, end = metrics.sidePadDp.dp,
                top = metrics.topPadDp.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                // Header band: same height on EVERY user page.
                Box(Modifier.fillMaxWidth().height(metrics.headerHeightDp.dp)) {
                    when {
                        pageIndex == -2 -> Column {
                            Row(verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()) {
                                Text(tr("Widgets"), color = theme.homeText,
                                    fontSize = (24 * metrics.scale).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f))
                                Surface(shape = RoundedCornerShape(50), color = theme.sheet,
                                    modifier = Modifier.border(1.dp, theme.border,
                                        RoundedCornerShape(50)).clickable { onAddWidget() }) {
                                    Text(tr("+ Add widget"), color = theme.onSheet,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = (14 * metrics.scale).sp,
                                        modifier = Modifier.padding(
                                            horizontal = (14 * metrics.scale).dp,
                                            vertical = (9 * metrics.scale).dp))
                                }
                            }
                            if (widgets.isEmpty()) Text(
                                tr("No widgets yet"),
                                color = theme.homeDim,
                                fontSize = (14 * metrics.scale).sp,
                                modifier = Modifier.padding(top = (10 * metrics.scale).dp))
                        }
                        else -> {}
                    }
                }
                Spacer(Modifier.height(metrics.headerGapDp.dp))
                // The grid: exactly columns x rows cells.
                Box(Modifier.width((columns * cellWDp).dp)
                    .height((rows * cellHDp).dp)
                    .onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        DropZones.grids[pageIndex] = DropZones.GridGeom(
                            page = pageIndex, left = pos.x, top = pos.y,
                            cellW = with(density) { cellWDp.dp.toPx() },
                            cellH = with(density) { cellHDp.dp.toPx() },
                            columns = columns, rows = rows,
                            padVPx = with(density) {
                                metrics.widgetPadVDp.dp.toPx() })
                    }) {
                    val hover = DropZones.hoverCell
                    val hoverHere = hover?.takeIf { it.first == pageIndex }?.second
                    // v54 widget/clock drag landing span.
                    val widgetDragHere = if (WidgetDragState.active &&
                        WidgetDragState.page == pageIndex)
                        WidgetDragState else null
                    if (editMode || hoverHere != null ||
                        widgetDragHere != null)
                        Canvas(Modifier.fillMaxSize()) {
                        val cw = size.width / columns; val ch = size.height / rows
                        // Cell fills + borders from the real geometry:
                        // obvious in edit mode, hover cell highlighted.
                        // v16: curved/rounded cell edges — each cell
                        // is an inset rounded rect echoing the icon
                        // squircle, instead of sharp square guides.
                        val inset = minOf(cw, ch) * 0.045f
                        val radius = CornerRadius(minOf(cw, ch) * 0.20f)
                        for (c in 0 until columns) for (r in 0 until rows) {
                            val isHover = hoverHere == (c to r)
                            drawRoundRect(
                                color = if (isHover) theme.accent.copy(alpha = .30f)
                                    else theme.homeText.copy(
                                        alpha = if ((c + r) % 2 == 0) .08f else .045f),
                                topLeft = Offset(cw * c + inset, ch * r + inset),
                                size = Size(cw - inset * 2, ch - inset * 2),
                                cornerRadius = radius)
                            drawRoundRect(
                                color = if (isHover) theme.accent
                                    else theme.accent.copy(alpha = .42f),
                                topLeft = Offset(cw * c + inset, ch * r + inset),
                                size = Size(cw - inset * 2, ch - inset * 2),
                                cornerRadius = radius,
                                style = Stroke(width = if (isHover) 3.5f else 1.8f))
                        }
                        // v54: exact landing span for a dragged
                        // widget/clock — accent will land there,
                        // red is blocked (drop returns it home).
                        widgetDragHere?.let { wd ->
                            val dc = wd.col.coerceIn(0, columns - 1)
                            val dr = wd.row.coerceIn(0, rows - 1)
                            val dw = wd.cols.coerceIn(1, columns - dc)
                            val dh = wd.rows.coerceIn(1, rows - dr)
                            val colour = if (wd.valid) theme.accent
                                else Color(0xFFE5484D)
                            // v60: landing rect = widget
                            // footprint exactly (6% cell pad),
                            // so ghost, highlight and dropped
                            // widget all share one geometry.
                            val wInset = cw * if (wd.widgetId ==
                                WidgetDragState.CLOCK_ID) 0.045f
                                else 0.06f
                            val wInsetY = if (wd.widgetId ==
                                WidgetDragState.CLOCK_ID) wInset
                                else with(density) {
                                    metrics.widgetPadVDp.dp
                                        .toPx() }
                            drawRoundRect(
                                color = colour.copy(alpha = .28f),
                                topLeft = Offset(cw * dc + wInset,
                                    ch * dr + wInsetY),
                                size = Size(cw * dw - wInset * 2,
                                    ch * dh - wInsetY * 2),
                                cornerRadius = radius)
                            drawRoundRect(
                                color = colour,
                                topLeft = Offset(cw * dc + wInset,
                                    ch * dr + wInsetY),
                                size = Size(cw * dw - wInset * 2,
                                    ch * dh - wInsetY * 2),
                                cornerRadius = radius,
                                style = Stroke(width = 3.5f))
                        }
                    }
                    // v24 clock footprint: occupies the top grid
                    // rows. In edit mode the footprint is drawn
                    // and labelled so it is obvious icons cannot
                    // go there; drops there land in the nearest
                    // free cell (reserved cells in Prefs).
                    var clockDragOffset by remember(pageIndex) {
                        mutableStateOf(Offset.Zero) }
                    // v55: stationary root origin for drag maths
                    // (see widget drag root-cause note).
                    var clockRoot by remember(pageIndex) {
                        mutableStateOf(Offset.Zero) }
                    val clockPreview = PushPreviewState
                        .widgetTarget(pageIndex,
                            WidgetDragState.CLOCK_ID)
                    val clockPreviewDy by animateFloatAsState(
                        if (clockPreview != null)
                            (clockPreview.second - clockRowHere) *
                                cellHDp
                        else 0f, tween(220),
                        label = "pushPreviewClockDy")
                    if (clockRows > 0) Box(
                        Modifier.offset {
                                IntOffset(clockDragOffset.x.toInt(),
                                    ((clockRowHere * cellHDp +
                                        clockPreviewDy) *
                                        density.density).toInt() +
                                        clockDragOffset.y.toInt()) }
                            .alpha(if (WidgetDragState.widgetId ==
                                WidgetDragState.CLOCK_ID) 0f else 1f)
                            .zIndex(if (WidgetDragState.widgetId ==
                                WidgetDragState.CLOCK_ID) 30f else 0f)
                            .onGloballyPositioned {
                                if (clockDragOffset == Offset.Zero)
                                    clockRoot = it.positionInRoot() }
                            .width((columns * cellWDp).dp)
                            .height((clockRows * cellHDp).dp)
                            .then(if (editMode) Modifier
                                .padding((cellWDp * 0.045f).dp)
                                .clip(RoundedCornerShape((cellWDp * 0.20f).dp))
                                .background(theme.accent.copy(alpha = .12f))
                                .border(1.8.dp, theme.accent.copy(alpha = .65f),
                                    RoundedCornerShape((cellWDp * 0.20f).dp))
                                else Modifier)
                            .padding(start = (cellWDp * 0.06f).dp,
                                end = (cellWDp * 0.06f).dp,
                                bottom = (cellWDp * 0.04f).dp)) {
                        ClockWidget(prefs, metrics.scale,
                            onLongPress = onClockSettings)
                        if (editMode) Text(
                            tr("Clock") +
                                " \u00b7 $columns\u00d7$clockRows",
                            color = theme.accent,
                            fontSize = (11 * metrics.scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.align(Alignment.TopEnd)
                                .padding(top = 2.dp, end = 4.dp))
                        // v54: drag the clock in page edit like a
                        // widget — long-press, drag to a clear
                        // pair of rows (highlight shows the exact
                        // landing span), sideways past the edge
                        // moves it to the next/previous page.
                        // Tap still opens clock settings.
                        if (editMode) Box(Modifier.fillMaxSize()
                            .semantics { contentDescription =
                                tr("Move clock") }
                            .pointerInput(pageIndex, columns, rows,
                                clockRowHere) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val down = awaitPointerEvent(
                                            PointerEventPass.Initial)
                                            .changes.firstOrNull {
                                                it.changedToDown() }
                                            ?: continue
                                        down.consume()
                                        InteractionGuard.claimEditDrag(true)
                                        val start = down.position
                                        val downRoot = clockRoot + start
                                        val startTime = down.uptimeMillis
                                        var lastTime = startTime
                                        var pickedUp = false
                                        var dragging = false
                                        var accum = Offset.Zero
                                        var rawAccum = Offset.Zero
                                        var pickupRaw = Offset.Zero
                                        while (true) {
                                            val remaining = (450L -
                                                (lastTime - startTime))
                                                .coerceAtLeast(1L)
                                            val ev = withTimeoutOrNull(
                                                remaining) {
                                                awaitPointerEvent(
                                                    PointerEventPass.Initial) }
                                            if (ev == null) {
                                                if (!pickedUp &&
                                                    !InteractionGuard
                                                        .longPressSuppressed()) {
                                                    pickedUp = true
                                                    pickupRaw = rawAccum
                                                    Haptics.pickup() }
                                                continue
                                            }
                                            ev.changes.forEach {
                                                it.consume() }
                                            val ch = ev.changes
                                                .firstOrNull {
                                                    it.id == down.id }
                                                ?: break
                                            lastTime = ch.uptimeMillis
                                            // v55 ROOT CAUSE: accum
                                            // from ROOT coordinates.
                                            // positionChange() is
                                            // local to the moving
                                            // element, so once the
                                            // clock followed the
                                            // finger the deltas
                                            // collapsed and the drag
                                            // never travelled
                                            // (Barney video). Root
                                            // maths cannot feed back.
                                            rawAccum = clockRoot +
                                                clockDragOffset +
                                                ch.position - downRoot
                                            // v55: in page edit a
                                            // direct drag moves the
                                            // clock immediately (no
                                            // 450ms hold first —
                                            // the video shows that
                                            // expectation), unless
                                            // this touch is already
                                            // a page swipe.
                                            if (!dragging &&
                                                hypot(rawAccum.x,
                                                    rawAccum.y) >
                                                viewConfiguration.touchSlop &&
                                                !InteractionGuard
                                                    .pageSwiping) {
                                                dragging = true
                                                pickedUp = true
                                                if (pickupRaw ==
                                                    Offset.Zero)
                                                    pickupRaw = rawAccum
                                                InteractionGuard
                                                    .setIconDragging(true)
                                                Haptics.pickup()
                                            }
                                            accum = rawAccum - pickupRaw
                                            if (dragging) {
                                                // v56: hand the drag to
                                                // the root session (same
                                                // edge-dwell page turns
                                                // as icons); this page-
                                                // local detector is done.
                                                // v60: ghost = the
                                                // edit frame exactly
                                                // (4.5% cell pad),
                                                // matching landing.
                                                val padPx = with(density) {
                                                    (cellWDp * 0.045f)
                                                        .dp.toPx() }
                                                val wPx = with(density) {
                                                    (cellWDp * columns)
                                                        .dp.toPx() } -
                                                    padPx * 2
                                                val hPx = with(density) {
                                                    (cellHDp * clockRows)
                                                        .dp.toPx() } -
                                                    padPx * 2
                                                // v61: raw accum —
                                                // ghost tracks finger.
                                                val topLeft = clockRoot +
                                                    rawAccum + Offset(
                                                        padPx, padPx)
                                                WidgetDragState.begin(
                                                    WidgetDragState.CLOCK_ID,
                                                    pageIndex, 0,
                                                    clockRowHere,
                                                    columns, clockRows,
                                                    columns, rows,
                                                    topLeft + Offset(
                                                        wPx / 2, hPx / 2),
                                                    topLeft, wPx, hPx,
                                                    tr("Clock"),
                                                    onDrop = {
                                                        val dest =
                                                            WidgetDragState.page
                                                        val destRow =
                                                            WidgetDragState.row
                                                        val ok =
                                                            WidgetDragState.valid &&
                                                            prefs.moveClockExact(
                                                                dest, destRow,
                                                                columns, rows)
                                                        if (ok)
                                                            Haptics.dropSuccess()
                                                        else {
                                                            Haptics.error()
                                                            if (dest != pageIndex &&
                                                                pageIndex !in DropZones.visiblePages)
                                                                onMoveToPage(
                                                                    pageIndex)
                                                        }
                                                        clockDragOffset =
                                                            Offset.Zero
                                                    },
                                                    onCancel = {
                                                        clockDragOffset =
                                                            Offset.Zero
                                                        if (WidgetDragState.page !=
                                                            pageIndex &&
                                                            pageIndex !in DropZones.visiblePages)
                                                            onMoveToPage(
                                                                pageIndex)
                                                    })
                                                break
                                            }
                                            if (ch.changedToUp() ||
                                                !ch.pressed) {
                                                InteractionGuard.claimEditDrag(false)
                                                onClockSettings()
                                                break
                                            }
                                        }
                                    }
                                }
                            })
                    }
                    // v47: unplaced items are NOT drawn —
                    // coercing -1 to 0,0 put them over the
                    // clock. ensurePlaced homes them (new
                    // page if needed) before they appear.
                    widgets.filter { it.col >= 0 && it.row >= 0 }
                        .forEach { placed ->
                        val col = placed.col.coerceIn(0, (columns - placed.cols).coerceAtLeast(0))
                        val row = placed.row.coerceIn(0, (rows - placed.rows).coerceAtLeast(0))
                        // v103 push preview: glide to the
                        // displaced cell before the drop.
                        val previewCell = PushPreviewState
                            .widgetTarget(pageIndex, placed.widgetId)
                        val previewDx by animateFloatAsState(
                            if (previewCell != null)
                                (previewCell.first - col) * cellWDp
                            else 0f, tween(220),
                            label = "pushPreviewDx")
                        val previewDy by animateFloatAsState(
                            if (previewCell != null)
                                (previewCell.second - row) * cellHDp
                            else 0f, tween(220),
                            label = "pushPreviewDy")
                        Box(Modifier.offset(x = (col * cellWDp + previewDx).dp, y = (row * cellHDp + previewDy).dp)
                            .zIndex(if (WidgetDragState.widgetId ==
                                placed.widgetId) 30f else 0f)
                            .width((placed.cols.coerceAtMost(columns) * cellWDp).dp)
                            .height((placed.rows.coerceAtMost(rows) * cellHDp).dp)
                            .padding(horizontal = (cellWDp * 0.06f).dp,
                                vertical = metrics.widgetPadVDp.dp)) {
                            WidgetView(prefs, placed, widgetHost,
                                apps = apps,
                                editMode = editMode,
                                onEnterEditMode = onEnterEditMode,
                                gridCols = columns,
                                gridRows = rows,
                                cellWidthDp = cellWDp, cellHeightDp = cellHDp,
                                padVDp = metrics.widgetPadVDp,
                                maxCols = (columns - col).coerceAtLeast(1),
                                maxRows = (rows - row).coerceAtLeast(1),
                                originCol = col, originRow = row,
                                scale = metrics.scale,
                                onResizeMode = onWidgetResize,
                                onMoveToPage = onMoveToPage,
                                onDropMove = { offsetPx ->
                                    val dCol = Math.round(offsetPx.x /
                                        with(density) { cellWDp.dp.toPx() })
                                    val dRow = Math.round(offsetPx.y /
                                        with(density) { cellHDp.dp.toPx() })
                                    val gridWpx = with(density) { (cellWDp * columns).dp.toPx() }
                                    when {
                                        offsetPx.x > gridWpx * 0.42f &&
                                            placed.page in 0 until prefs.userPageCount - 1 -> {
                                            prefs.moveWidgetToPage(placed.widgetId, placed.page + 1)
                                            onMoveToPage(placed.page + 1)
                                        }
                                        offsetPx.x < -gridWpx * 0.42f && placed.page > 0 -> {
                                            prefs.moveWidgetToPage(placed.widgetId, placed.page - 1)
                                            onMoveToPage(placed.page - 1)
                                        }
                                        offsetPx.x > gridWpx * 0.42f && placed.page == -2 -> {
                                            prefs.moveWidgetToPage(placed.widgetId, 0)
                                            onMoveToPage(0)
                                        }
                                        // v54: exact-cell drop like
                                        // apps — blocked span cancels
                                        // back to origin.
                                        else -> if (!prefs.moveWidgetExact(
                                                placed.widgetId, placed.page,
                                                col + dCol, row + dRow,
                                                columns, rows))
                                            Haptics.error()
                                            else Haptics.dropSuccess()
                                    }
                                })
                        }
                    }
                    pinned.filter { it.col >= 0 && it.row >= 0 }
                        .forEachIndexed { index, pin ->
                        val folder = prefs.folderForKey(pin.key)
                        val app = folder?.let { prefs.folderEntry(it) }
                            ?: byKey[pin.key] ?: return@forEachIndexed
                        val col = pin.col.coerceIn(0, columns - 1)
                        val row = pin.row.coerceIn(0, rows - 1)
                        val isDragging = IconDragGhost.sourceKey == pin.key
                        var rootCenter by remember(pin.key) { mutableStateOf(Offset.Zero) }
                        var dragOffset by remember(pin.key) { mutableStateOf(Offset.Zero) }
                        // v102 (Barney): icons aligned with
                        // widgets of the same vertical span —
                        // the icon cell carries the same top
                        // inset as a widget footprint (6% of
                        // a cell), so a 2-row widget's top
                        // and bottom line up with the two
                        // icon rows beside it.
                        val previewCell = PushPreviewState
                            .iconTarget(pageIndex, pin.key)
                        val previewDx by animateFloatAsState(
                            if (previewCell != null)
                                (previewCell.first - col) * cellWDp
                            else 0f, tween(220),
                            label = "pushPreviewIconDx")
                        val previewDy by animateFloatAsState(
                            if (previewCell != null)
                                (previewCell.second - row) * cellHDp
                            else 0f, tween(220),
                            label = "pushPreviewIconDy")
                        Box(Modifier.offset(x = (col * cellWDp + previewDx).dp, y = (row * cellHDp + previewDy).dp)
                            .width(cellWDp.dp).height(cellHDp.dp)
                            .alpha(if (isDragging) 0.18f else 1f)
                            .onGloballyPositioned { coords ->
                                if (!isDragging) rootCenter = coords.positionInRoot() +
                                    Offset(coords.size.width / 2f, coords.size.height / 2f)
                            },
                            // v102 (Barney): centre in the
                            // cell; widget vertical pad is
                            // half the slack (pageMetrics),
                            // so icon rows and same-span
                            // widgets align top AND bottom.
                            contentAlignment = Alignment.Center) {
                            val dragStart = {
                                dragWasEdit = editMode
                                onEnterEditMode()
                                dragOffset = Offset.Zero
                                IconDragGhost.begin(app, DragSource.Page, pageIndex,
                                    rootCenter, metrics.iconSizeDp,
                                    onMenu = { if (dragWasEdit) onLongPressApp(app) },
                                    onLongerPressMenu = { onLongPressApp(app) })
                            }
                            val dragMove: (Offset) -> Unit = {
                                dragOffset += it
                                IconDragGhost.move(rootCenter + dragOffset) }
                            val dragEnd = { dragOffset = Offset.Zero }
                            // v136: non-gesture edit entry
                            // (outside edit) and one-cell
                            // moves (inside edit, swapping
                            // with a pinned neighbour) —
                            // the drag equivalents.
                            val pinActions: List<A11yAction> =
                                if (!editMode) listOf(
                                    tr("Edit home screen") to {
                                        onEnterEditMode()
                                        Unit })
                                else buildList {
                                    a11yGridMoveActions(
                                        col, row, columns, rows)
                                        .forEach { move ->
                                            val (dc, dr) = when (move) {
                                                A11yMove.Left -> -1 to 0
                                                A11yMove.Right -> 1 to 0
                                                A11yMove.Up -> 0 to -1
                                                else -> 0 to 1 }
                                            add(tr(when (move) {
                                                A11yMove.Left ->
                                                    "Move left"
                                                A11yMove.Right ->
                                                    "Move right"
                                                A11yMove.Up ->
                                                    "Move up"
                                                else -> "Move down" })
                                                to {
                                                if (prefs
                                                        .movePinnedByCell(
                                                            pin.key,
                                                            pageIndex,
                                                            dc, dr,
                                                            columns,
                                                            rows))
                                                    Haptics
                                                        .dropSuccess()
                                                else Haptics.error()
                                                Unit })
                                        }
                                    add(tr("Remove from home") to {
                                        if (folder != null)
                                            prefs.dissolveFolder(
                                                folder.id, pageIndex)
                                        else prefs.unpinApp(app)
                                        Unit })
                                }
                            if (folder != null) FolderIcon(folder, apps,
                                prefs.showLabels, iconSize = metrics.iconSizeDp,
                                editMode = editMode, labelSp = metrics.labelSp,
                                labelWidthDp = cellWDp * 0.96f,
                                onRemove = { prefs.dissolveFolder(folder.id, pageIndex) },
                                onLongPress = onLongPressApp, entry = app,
                                onIconDragStart = dragStart, onIconDrag = dragMove,
                                onIconDragEnd = dragEnd, onIconDragCancel = dragEnd,
                                a11yActions = pinActions)
                            else AppIcon(app, prefs.showLabels,
                                onLongPress = onLongPressApp,
                                iconSize = metrics.iconSizeDp, editMode = editMode,
                                labelSp = metrics.labelSp,
                                labelWidthDp = cellWDp * 0.96f,
                                onRemove = { prefs.unpinApp(app) },
                                jiggleSeed = index, dragManaged = true,
                                onIconDragStart = dragStart, onIconDrag = dragMove,
                                onIconDragEnd = dragEnd, onIconDragCancel = dragEnd,
                                a11yActions = pinActions)
                        }
                    }
                }
            }
        }
    }
}

/** v101 (Barney): built-in Suggested apps widget
 *  content. Same habit ranking as the App Library
 *  Suggested category (smartDockFill, deduped by
 *  package, hidden apps already filtered by the
 *  caller), refreshed on SuggestionRefresh (resume/
 *  unlock) and app inventory changes — event-driven,
 *  no polling. One icon per native cell; scale-up
 *  grows icons, count stays. Tap launches (edit mode
 *  overlay blocks taps, like every widget). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SuggestedWidgetContent(apps: List<AppEntry>,
                           nativeCols: Int, nativeRows: Int,
                           scaleFactor: Float,
                           editMode: Boolean) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    // v219 (L1): seed from the persisted last
    // computed shelf (packages + order + reason) —
    // the shelf was per-composition state starting
    // empty, so it blanked-then-populated on EVERY
    // recreation, warm or cold. The recompute below
    // still runs and replaces it when it lands.
    var suggested by remember(apps) {
        mutableStateOf(
            DerivedHomeStore.loadShelfApps(context,
                apps)) }
    var topReason by remember(apps) {
        mutableStateOf<String?>(
            DerivedHomeStore.loadShelf(context)?.reason) }
    val prefs = PrefsStore.get(context)
    LaunchedEffect(apps, SuggestionRefresh.tick,
        prefs.intentShowReasons) {
        suggested = withContext(Dispatchers.IO) {
            val ranked = smartDockFill(context, apps,
                emptyList(), 24)
            if (ranked.size >= 4) ranked
            else {
                val suppressed =
                    IntentStore.suppressedPackages(context)
                (ranked + apps.filter { a ->
                    a.packageName !in suppressed &&
                    ranked.none {
                        it.packageName == a.packageName } })
                    .take(24)
            }
        }
        topReason = if (!prefs.intentShowReasons ||
            !prefs.intentEngineEnabled ||
            prefs.intentPausedUntil >
                System.currentTimeMillis() ||
            suggested.isEmpty()) null
            else withContext(Dispatchers.IO) {
                IntentStore.rankingFor(context,
                    suggested.first(), apps)?.let {
                    IntentStore.reasonText(it, apps) } }
        // v219 (L1): a landed shelf is the next
        // recreation's seed.
        DerivedHomeStore.saveShelf(context,
            suggested.map { it.packageName }, topReason)
    }
    val count = suggestedWidgetCount(nativeCols, nativeRows)
    val shown = suggested.take(count)
    val cols = nativeCols.coerceAtLeast(1)
    // 1-row strip stays icon-only (settled design);
    // header + labels appear from 2 native rows up.
    val showHeader = nativeRows >= 2
    val shownRows = if (shown.isEmpty()) 1
        else (shown.size + cols - 1) / cols
    // v115: no border of its own — the shared widget
    // frame (WidgetView outer box) draws the same
    // hairline native widgets get.
    Surface(shape = RoundedCornerShape(
            WIDGET_FRAME_RADIUS_DP.dp),
        color = theme.sheet.copy(alpha = .55f),
        modifier = Modifier.fillMaxSize()
            .then(if (editMode) Modifier.a11yClear()
                else Modifier)) {
        // v105 (Barney screenshot, outer portrait 4x2:
        // bottom-row labels cut off by the widget edge):
        // icon was a fixed 40dp x scaleFactor and the
        // header/labels had no explicit lineHeight, so
        // they inherited the ambient line box; header +
        // rows of icon+label+padding then exceeded the
        // footprint on short cells (outer portrait,
        // landscape/book halves, scale-up) and Compose
        // clipped the overflow at the bottom. Now the
        // real footprint is measured and budgeted:
        // padding + header + per-row (cell padding +
        // icon + label line) always fits, shrinking the
        // icon first and the label/header type only in
        // very tight heights. Rows/cells are weighted,
        // so each tap target still fills its whole cell
        // however small the icon gets, and edit-mode
        // drag (overlay-owned, no clickable here) is
        // untouched.
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val fontScale = LocalDensity.current.fontScale
                .coerceIn(0.5f, 3f)
            val innerW = if (maxWidth.value.isFinite())
                maxWidth.value else cols * 90f
            val innerH = if (maxHeight.value.isFinite())
                maxHeight.value
                else nativeRows.coerceAtLeast(1) * 90f
            val tight = innerH < 130f
            val vPad = if (tight) 6f else 8f
            val headerSp = if (tight) 11.5f else 13f
            val glyphDp = if (tight) 12f else 14f
            val headerH = if (showHeader) maxOf(glyphDp,
                headerSp * 1.25f * fontScale) else 0f
            val reasonH = if (showHeader && nativeRows >= 3 &&
                topReason != null) 16f else 0f
            val rowH = ((innerH - vPad * 2 - headerH - reasonH) /
                shownRows).coerceAtLeast(1f)
            val cellPadV = if (rowH < 48f) 1f else 2f
            val labelSp = if (!showHeader || rowH >= 40f)
                10f else (rowH * 0.25f).coerceIn(8.5f, 10f)
            val labelH = if (showHeader)
                labelSp * 1.28f * fontScale else 0f
            val cellW = ((innerW - 20f) / cols)
                .coerceAtLeast(1f)
            val iconDp = minOf(
                (40f * scaleFactor).coerceAtMost(72f),
                rowH - cellPadV * 2 - labelH,
                cellW - 8f).coerceAtLeast(12f)
            Column(Modifier.fillMaxSize()
                .padding(horizontal = 10.dp,
                    vertical = vPad.dp)) {
                if (showHeader) Row(
                    verticalAlignment =
                        Alignment.CenterVertically) {
                    DuoGlyph("sparkle", BookAiPurple,
                        glyphDp.dp)
                    Spacer(Modifier.width(5.dp))
                    Text(tr("For now"),
                        color = theme.onSheet,
                        fontSize = headerSp.sp,
                        lineHeight = (headerSp * 1.25f).sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                }
                if (showHeader && nativeRows >= 3 &&
                    topReason != null) Text(topReason!!,
                    color = theme.onSheet.copy(alpha = .62f),
                    fontSize = 11.sp, lineHeight = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(
                        start = glyphDp.dp + 5.dp, bottom = 2.dp))
                if (shown.isEmpty()) Box(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center) {
                    Text(tr("For now"),
                        color = theme.onSheet.copy(alpha = .6f),
                        fontSize = headerSp.sp,
                        lineHeight = (headerSp * 1.25f).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                } else Column(
                    Modifier.weight(1f).fillMaxWidth()) {
                    shown.chunked(cols)
                        .forEach { rowApps ->
                        Row(Modifier.weight(1f)
                            .fillMaxWidth()) {
                            rowApps.forEach { app ->
                                var sugBounds by remember(app.packageName) {
                                    mutableStateOf<android.graphics.Rect?>(null) }
                                val sugHost = LocalView.current
                                Column(
                                    horizontalAlignment =
                                        Alignment.CenterHorizontally,
                                    verticalArrangement =
                                        Arrangement.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .onGloballyPositioned { c ->
                                            val b = c.boundsInWindow()
                                            sugBounds = android.graphics.Rect(
                                                b.left.toInt(), b.top.toInt(),
                                                b.right.toInt(), b.bottom.toInt()) }
                                        .clip(RoundedCornerShape(14.dp))
                                        // v104: no clickable at
                                        // all in edit mode — a
                                        // disabled clickable still
                                        // competes for the drag
                                        // that should move the
                                        // widget like any other.
                                        // Tap only: long-press
                                        // on this widget enters
                                        // page edit (container
                                        // observer) and must not
                                        // collide with feedback.
                                        // Why this? lives in the
                                        // app menu + Settings.
                                        .then(if (editMode)
                                            Modifier.a11yClear()
                                            else Modifier.clickable {
                                                launchApp(context, app,
                                                    sugHost, sugBounds)
                                            }.a11yMergedButton(
                                                app.label) {
                                                launchApp(context, app,
                                                    sugHost, sugBounds)
                                            })
                                        .padding(
                                            vertical = cellPadV.dp,
                                            horizontal = 2.dp)) {
                                    val icon = displayIconOf(app)
                                    if (icon != null) Image(icon,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(iconDp.dp)
                                            .clip(currentIconShape()))
                                    else Box(Modifier.size(iconDp.dp)
                                        .clip(currentIconShape())
                                        .background(theme.iconBg),
                                        contentAlignment =
                                            Alignment.Center) {
                                        val letterSp = (iconDp *
                                            0.45f).coerceIn(9f, 16f)
                                        Text(app.label.take(1),
                                            color = theme.onSheet,
                                            fontSize = letterSp.sp,
                                            lineHeight =
                                                (letterSp * 1.1f).sp,
                                            fontWeight =
                                                FontWeight.Bold)
                                    }
                                    if (showHeader) Text(app.label,
                                        color = theme.onSheet,
                                        fontSize = labelSp.sp,
                                        lineHeight =
                                            (labelSp * 1.28f).sp,
                                        maxLines = 1,
                                        overflow =
                                            TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier =
                                            Modifier.fillMaxWidth())
                                }
                            }
                            // Keep partial rows aligned.
                            repeat(cols - rowApps.size) {
                                Spacer(Modifier.weight(1f)
                                    .fillMaxHeight()) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WidgetView(prefs: Prefs, placed: PlacedWidget, widgetHost: AppWidgetHost,
               apps: List<AppEntry> = emptyList(),
               editMode: Boolean = false,
               onEnterEditMode: () -> Unit = {},
               gridCols: Int = 4, gridRows: Int = 5,
               cellWidthDp: Float = 90f, cellHeightDp: Float = 104f,
               padVDp: Float = -1f,
               maxCols: Int = 8, maxRows: Int = 6, scale: Float = 1f,
               originCol: Int = 0, originRow: Int = 0,
               onResizeMode: () -> Unit = {},
               onMoveToPage: (Int) -> Unit = {},
               onDropMove: (Offset) -> Unit = {}) {
    // v9: resize inline on the widget (border + Remove/Done
    // bar; v47 preset size chips, v51 drag handles removed)
    // instead of the Narrower/Wider button dialog. Inline
    // mode also fixes the edit sheet showing behind the widget dialog, and
    // onResizeMode closes the edit menu if it was open. Home long-press is
    // 620ms vs widget 450ms so the edit sheet cannot win the race either.
    val context = LocalContext.current
    val density = LocalDensity.current
    val theme = LocalDuoTheme.current
    var resizeMode by remember(placed.widgetId) { mutableStateOf(false) }
    // v103 (Dávid): widget's own settings were
    // inaccessible — long-press only opened launcher
    // edit. Configure button in the edit panel when
    // the provider has a configure activity; result
    // (OK or cancel) refreshes the host view.
    var configureTick by remember(placed.widgetId) {
        mutableIntStateOf(0) }
    val widgetConfigureLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts
                .StartActivityForResult()) {
            configureTick++ }
    // v11 guard fix: sync from state, and ALWAYS clear on dispose with a
    // Unit key (the old effect read the already-cleared state on dispose
    // and left the guard stuck true — no settings/swipe/gestures after).
    // v14 HARD GATE: widgetEditing (compose state) locks the pager and
    // every home gesture detector for the whole edit — resize, move-drag
    // and handle-drag alike. Cleared on Done/Remove/back/dispose.
    // v15 ROOT CAUSE fix: owner-counted gate. v14 every WidgetView ran
    // updateWidgetEditing(false) on first composition, so any other
    // widget composing cleared the gate mid-edit and pull gestures
    // fired. Each widget now owns only its own flag.
    LaunchedEffect(resizeMode, placed.widgetId) {
        InteractionGuard.updateWidgetEditing(resizeMode, placed.widgetId)
        if (!resizeMode &&
                InteractionGuard.editingWidgetId ==
                    placed.widgetId)
            InteractionGuard.editingWidgetId = null }
    // v108: single edit panel — another widget
    // claiming the panel closes this one.
    LaunchedEffect(InteractionGuard.editingWidgetId) {
        if (resizeMode &&
                InteractionGuard.editingWidgetId !=
                    placed.widgetId) {
            resizeMode = false
            InteractionGuard.updateWidgetEditing(
                false, placed.widgetId) } }
    // v48 (Barney): widgets are editable ONLY in page-edit
    // mode — leaving page edit closes widget editing too.
    LaunchedEffect(editMode) {
        if (!editMode && resizeMode) {
            resizeMode = false
            InteractionGuard.updateWidgetEditing(false, placed.widgetId)
        }
    }
    DisposableEffect(placed.widgetId) {
        onDispose {
            DropZones.widgetBounds.remove(placed.widgetId)
            DropZones.widgetPullExempt.remove(placed.widgetId)
            // v56: a root drag session for this widget owns
            // the gates until drop/cancel, even if this page
            // unmounts mid page-turn.
            if (WidgetDragState.widgetId != placed.widgetId) {
                InteractionGuard.updateWidgetEditing(false,
                    placed.widgetId)
                InteractionGuard.setIconDragging(false)
            }
        } }
    var previewCols by remember(placed.widgetId, placed.cols) { mutableIntStateOf(placed.cols) }
    var previewRows by remember(placed.widgetId, placed.rows) { mutableIntStateOf(placed.rows) }
    var containerWidthPx by remember { mutableIntStateOf(1) }
    // v55: stationary root origin of the widget container, for
    // root-coordinate drag maths (see edit detector note).
    var widgetRoot by remember(placed.widgetId) {
        mutableStateOf(Offset.Zero) }
    // v13 widget move-drag state (reorder / page move / remove zone).
    var moveOffset by remember(placed.widgetId) { mutableStateOf(Offset.Zero) }
    var moveDragging by remember(placed.widgetId) { mutableStateOf(false) }
    // v54 widget drag landing: exact target cell + validity for
    // the page highlight (accent lands, red cancels home).
    fun updateDragHighlight(offset: Offset) {
        val cellWpx = with(density) { cellWidthDp.dp.toPx() }
        val cellHpx = with(density) { cellHeightDp.dp.toPx() }
        val targetCol = originCol + Math.round(offset.x / cellWpx)
        val targetRow = originRow + Math.round(offset.y / cellHpx)
        val occ = occupiedCells(prefs.pinnedApps, prefs.placedWidgets,
            placed.page, gridCols, gridRows,
            exceptWidgetId = placed.widgetId,
            reservedCells = prefs.clockCells(placed.page,
                gridCols, gridRows))
        val valid = widgetSpanFree(occ, gridCols, gridRows,
            targetCol, targetRow, placed.cols, placed.rows) ||
            planIconPush(prefs.pinnedApps, placed.page,
                occupiedCells(emptyList(),
                    prefs.placedWidgets, placed.page,
                    gridCols, gridRows,
                    exceptWidgetId = placed.widgetId,
                    reservedCells = prefs.clockCells(
                        placed.page, gridCols, gridRows)),
                gridCols, gridRows, targetCol, targetRow,
                placed.cols, placed.rows)
                ?.isNotEmpty() == true
        if (WidgetDragState.widgetId != placed.widgetId ||
            WidgetDragState.col != targetCol ||
            WidgetDragState.row != targetRow ||
            WidgetDragState.valid != valid)
            WidgetDragState.update(placed.widgetId, placed.page,
                targetCol, targetRow, placed.cols, placed.rows, valid)
    }
    fun endWidgetDrag() {
        moveOffset = Offset.Zero; moveDragging = false
        if (WidgetDragState.widgetId == placed.widgetId)
            WidgetDragState.clear()
        InteractionGuard.setIconDragging(false)
    }
    /** v56: hand a started widget drag to the root session —
     *  same edge-dwell page turns as icons, ghost at root,
     *  landing span on the destination page, blocked drop
     *  returns to origin page+cell. */
    fun beginWidgetSession(accum: Offset, removeAware: Boolean) {
        // v60: ghost = drawn footprint (span minus pads),
        // origin = widgetRoot (already inside the pad).
        val padDpNow = cellWidthDp * 0.06f
        val wPx = with(density) {
            (placed.cols * cellWidthDp - padDpNow * 2).dp.toPx() }
        val hPx = with(density) {
            (placed.rows * cellHeightDp -
                (if (padVDp >= 0f) padVDp else padDpNow) * 2)
                .dp.toPx() }
        val topLeft = widgetRoot + accum
        val label = try {
            AppWidgetManager.getInstance(context)
                .getAppWidgetInfo(placed.widgetId)
                ?.loadLabel(context.packageManager)?.toString()
        } catch (e: Exception) { null }
            ?: if (isSuggestedWidget(placed.widgetId))
                tr("For now") else "Widget"
        moveDragging = true
        // v102 (Barney): dragging dismisses the edit
        // panel for every widget — built-in Suggested
        // used to keep it overlapping the ghost while a
        // native widget dragged clean. Tap Edit after
        // the drop to reopen it.
        if (resizeMode) resizeMode = false
        InteractionGuard.updateWidgetEditing(true, placed.widgetId)
        WidgetDragState.begin(
            placed.widgetId, placed.page, originCol, originRow,
            placed.cols, placed.rows, gridCols, gridRows,
            topLeft + Offset(wPx / 2, hPx / 2), topLeft,
            wPx, hPx, label, removeAware = removeAware,
            removeZoneBottomPx = with(density) {
                WIDGET_REMOVE_ZONE_BOTTOM_DP.dp.toPx() },
            onDrop = {
                val dest = WidgetDragState.page
                val destCol = WidgetDragState.col
                val destRow = WidgetDragState.row
                val decision = widgetDropDecision(
                    removeAware,
                    WidgetDragState.centerPx.y,
                    WidgetDragState.removeZoneBottomPx,
                    WidgetDragState.valid)
                when {
                    decision == WidgetDropDecision.Remove -> {
                        prefs.removeWidget(placed.widgetId)
                        try { widgetHost.deleteAppWidgetId(
                            placed.widgetId) }
                        catch (e: Exception) { }
                        resizeMode = false
                        Haptics.dropSuccess()
                    }
                    decision == WidgetDropDecision.Place &&
                        prefs.moveWidgetExact(
                        placed.widgetId, dest, destCol, destRow,
                        gridCols, gridRows) ->
                        Haptics.dropSuccess()
                    else -> {
                        Haptics.error()
                        if (dest != placed.page &&
                            placed.page !in DropZones.visiblePages)
                            onMoveToPage(placed.page)
                    }
                }
                endWidgetDrag()
                InteractionGuard.updateWidgetEditing(false,
                    placed.widgetId)
            },
            onCancel = {
                if (WidgetDragState.page != placed.page &&
                    placed.page !in DropZones.visiblePages)
                    onMoveToPage(placed.page)
                endWidgetDrag()
                InteractionGuard.updateWidgetEditing(false,
                    placed.widgetId)
            })
    }
    BackHandler(enabled = resizeMode) { resizeMode = false; InteractionGuard.updateWidgetEditing(false, placed.widgetId) }
    // v49: one entry point for widget editing, used by the
    // page-edit overlay and the host view's long-press.
    fun openWidgetEdit() {
        onResizeMode()
        InteractionGuard.editingWidgetId = placed.widgetId
        InteractionGuard.updateWidgetEditing(true, placed.widgetId)
        resizeMode = true
        Haptics.pickup()
    }
    fun handleWidgetLongPress() {
        // v55: a long-press that belongs to a page swipe (page
        // content travelling with the finger) must not enter
        // page edit — Barney's random-edit video.
        if (InteractionGuard.longPressSuppressed()) return
        InteractionGuard.appLongPressAt = System.currentTimeMillis()
        if (editMode) openWidgetEdit()
        else { onEnterEditMode(); Haptics.pickup() }
    }
    // v7: retry provider-info lookup a few times — right after binding,
    // Samsung can return null briefly, which v6 cached forever as
    // "unavailable" (widget never appeared).
    var info by remember(placed.widgetId) { mutableStateOf<AppWidgetProviderInfo?>(null) }
    LaunchedEffect(placed.widgetId) {
        // v104: built-ins (Clock/Suggested, id <= 0)
        // have no provider — never look one up.
        if (placed.widgetId <= 0)
            return@LaunchedEffect
        repeat(6) {
            val found = try { AppWidgetManager.getInstance(context).getAppWidgetInfo(placed.widgetId) }
                        catch (e: Exception) { null }
            if (found != null) { info = found; return@LaunchedEffect }
            delay(700)
        }
    }
    // v47: preview may grow past the space to the grid
    // edge — the validated resize re-homes it (nearest
    // free slot or a new page) instead of overlapping.
    val effCols = previewCols.coerceIn(1, gridCols.coerceAtLeast(1))
    val effRows = previewRows.coerceIn(1, gridRows.coerceAtLeast(1))
    // v13 smooth resize: size animates between snap points instead of
    // jumping a whole cell at a time while a handle is dragged.
    // v14: height is in grid cells (free placement), not fixed 104dp rows.
    // v15 perf + exactness: no animated size (it relaid out the widget
    // host view every frame and the preview never matched the cells).
    // v47: exact cell width in dp. The old fraction of
    // the CONTAINER was wrong whenever the widget did not
    // span the full grid (a 2-wide widget previewing 4
    // wide still drew 2 cells), so resizing looked broken.
    // v60 ROOT CAUSE (widget drag glitch, Barney video):
    // the caller pads the cell span by 6% of a cell, but
    // the widget box asked for the FULL span, so Compose
    // coerced it to the padded size while the drag ghost
    // and landing span used full-span maths — ghost
    // taller than the widget, offset from the landing
    // highlight, content decentred after drop. One
    // geometry now: footprint = span minus both pads,
    // used by the drawn box, ghost and landing inset.
    val padDp = cellWidthDp * 0.06f
    val padV = if (padVDp >= 0f) padVDp else padDp
    val animWidth = (effCols * cellWidthDp - padDp * 2).dp
    val animHeight = (effRows * cellHeightDp - padV * 2).dp
    // v117 (partner Brave widget): frame radius
    // capped by footprint height so a one-row
    // widget's pill curve cannot crop edge content.
    val frameRadiusDp = widgetFrameRadiusForHeightDp(
        scale, animHeight.value)
    // v57 scale-up: host is told the NATIVE span; the view
    // is laid out at native size and scaled up centred in
    // the footprint, so content is visually bigger without
    // the provider re-laying-out at the bigger size.
    // v202 Item W: hosted widgets no longer scale at all
    // (the distort layer is removed; the provider is told
    // the footprint). scaleFactor still drives the
    // built-in Suggested widget's own Compose content.
    val scaleFactor = placed.scalePct.coerceIn(50, 200) / 100f
    val nativeCols = if (placed.nativeCols > 0 &&
        effCols == placed.cols) placed.nativeCols
        else widgetNativeSpan(effCols, placed.scalePct)
    val nativeRows = if (placed.nativeRows > 0 &&
        effRows == placed.rows) placed.nativeRows
        else widgetNativeSpan(effRows, placed.scalePct)
    // v60: native view sized footprint/scaleFactor so the
    // scaled rendering fills the footprint exactly and
    // centres; whole-cell native sizes overflowed odd
    // spans (3 cells at 200% -> 2 native cells scaled to
    // 4) and clipped decentred. Provider options below
    // still report these dp, so its layout matches.
    // v202 Item W: the reported dp IS the footprint now
    // (see widgetFootprintDp) — layout matches by
    // construction, no scaling anywhere.
    val (footprintDp, reportedDp) = widgetFootprintDp(
        effCols, effRows, cellWidthDp, cellHeightDp,
        placed.scalePct, padV)
    // v202 Item W: the size reported to the
    // provider IS the footprint (widgetFootprintDp's
    // second pair) — the provider composes for the
    // exact box this view occupies.
    val reportedWidthDp = reportedDp.first
    val reportedHeightDp = reportedDp.second
    Box(Modifier.fillMaxWidth()
        .onGloballyPositioned {
            if (moveOffset == Offset.Zero)
                widgetRoot = it.positionInRoot()
            // v135: publish root bounds for the pull
            // reserved-zone check (visible pages only;
            // off-screen pager pages report off-screen
            // bounds that no on-screen touch matches).
            if (placed.page in DropZones.visiblePages) {
                DropZones.widgetBounds[placed.widgetId] =
                    it.boundsInRoot()
                // v219 (S-GATES b): the Suggested shelf
                // is tap-only — its bounds publish
                // pull-exempt; every other widget
                // (native hosted) stays gated.
                if (isSuggestedWidget(placed.widgetId))
                    DropZones.widgetPullExempt
                        .add(placed.widgetId)
                else DropZones.widgetPullExempt
                    .remove(placed.widgetId)
            } else {
                DropZones.widgetBounds.remove(placed.widgetId)
                DropZones.widgetPullExempt
                    .remove(placed.widgetId) } }
        .onSizeChanged { containerWidthPx = it.width.coerceAtLeast(1) }) {
        // Snap placeholder left behind while the widget is dragged.
        val draggingThis = WidgetDragState.widgetId == placed.widgetId
        if (moveDragging || draggingThis) Box(Modifier.width(animWidth)
            .height(animHeight)
            .border(2.dp, LocalDuoTheme.current.accent.copy(alpha = .55f),
                RoundedCornerShape(22.dp))
            .background(LocalDuoTheme.current.accent.copy(alpha = .10f),
                RoundedCornerShape(22.dp)))
        Box(Modifier.width(animWidth)
            .height(animHeight)
            .alpha(if (draggingThis) 0f else 1f)
            .zIndex(if (moveDragging) 8f else 0f)
            .offset { IntOffset(moveOffset.x.toInt(), moveOffset.y.toInt()) }
            .scale(if (moveDragging) 1.02f else 1f)
            // v72 (Dávid: widget content cut off): no
            // rounded clip on the host box by default.
            // The provider draws its own background/
            // corners; clipping to our 22dp shape cut
            // corner content (the Storage widget's
            // timestamp row) that the provider laid out
            // to its own bounds.
            // v101 (Barney): opt-in per widget — force a
            // square widget into the squircle outline
            // shown in page edit. Same shape/radius as
            // the edit border; clicks and scale-up
            // mapping are untouched (clip is draw-only
            // here, host outline below clips native).
            // v102 (Barney supersedes the v101 option):
            // every widget is forced into the squircle
            // outline, no Corners option.
            .clip(RoundedCornerShape(
                frameRadiusDp.dp))
            // v118 (David: weather widget originally
            // frameless, v115 hairline circled): no
            // border on native/Suggested/loading at
            // rest — Suggested keeps only its own
            // surface. Resize/edit accent outlines
            // remain.
            .then(if (resizeMode) Modifier.border(2.dp, LocalDuoTheme.current.accent,
                RoundedCornerShape(
                    frameRadiusDp.dp))
                else Modifier)
            .pointerInput(placed.widgetId, resizeMode, editMode, info != null) {
                // v104 (Barney video: Suggested drag
                // opened the edit panel instead of
                // moving): Suggested has no provider
                // info, so this fallback observer fired
                // handleWidgetLongPress after 450ms even
                // in page edit, flipping to resizeMode
                // mid-drag and killing the move. In
                // edit mode the edit overlay owns tap +
                // direct drag for every widget.
                if (resizeMode || editMode) return@pointerInput
                // Observe (Initial pass) for long-press without
                // stealing widget taps. v49: when the widget
                // itself is loaded the BookWidgetHostView owns
                // the long-press natively (it can cancel the
                // child's click; this observer cannot — that
                // was the v48 click-through). This observer is
                // only the fallback for the loading placeholder.
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitPointerEvent(PointerEventPass.Initial)
                            .changes.firstOrNull { it.changedToDown() } ?: continue
                        val start = down.position; val startTime = down.uptimeMillis
                        var lastTime = startTime; var fired = false
                        while (true) {
                            val remaining = (450L - (lastTime - startTime)).coerceAtLeast(1L)
                            val ev = withTimeoutOrNull(remaining) { awaitPointerEvent(PointerEventPass.Initial) }
                            if (ev == null) {
                                if (!fired) {
                                    fired = true
                                    if (info == null) handleWidgetLongPress()
                                }
                                continue
                            }
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            lastTime = ch.uptimeMillis
                            // v48: once the long-press fired, eat
                            // the release so it cannot click
                            // through into the widget's app.
                            if (fired) ch.consume()
                            if (ch.changedToUp() || !ch.pressed) break
                            if (hypot(ch.position.x - start.x, ch.position.y - start.y) > viewConfiguration.touchSlop) break
                        }
                    }
                }
            }) {
            val widgetInfo = info
            if (isSuggestedWidget(placed.widgetId)) {
                // v101 (Barney): built-in Suggested apps
                // widget — same ranking as the Library
                // Suggested category, tap launches.
                SuggestedWidgetContent(apps, nativeCols,
                    nativeRows, scaleFactor, editMode)
            } else if (widgetInfo == null) {
                Surface(color = Color.White.copy(alpha = .12f), modifier = Modifier.fillMaxSize()) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(tr("Widget loading / unavailable"), color = Color.White.copy(alpha = .8f), fontSize = 13.sp)
                    }
                }
            } else {
                // v58/v73 history: the host view was
                // scaled (graphicsLayer, then a native
                // child transform) so per-widget scale
                // rendered content bigger without the
                // provider re-laying-out.
                // v202 Item W (widget-host audit): the
                // whole distort layer is REMOVED. The
                // host view occupies the footprint, the
                // provider is told the footprint (below),
                // and the RemoteViews child lays out
                // natively in it — no scale transform,
                // no EXACTLY re-measure (BookWidgetHost
                // View is back to AppWidgetHostView's own
                // measure/layout). Izzy's sliced widgets
                // were the cost of the old arrangement:
                // content composed for one size, stretched
                // or cut into another.
                androidx.compose.runtime.key(configureTick) {
                AndroidView(modifier = Modifier
                    .align(Alignment.Center)
                    .requiredSize(animWidth, animHeight),
                    factory = { ctx ->
                        Log.i("Boo(k)", "widget createView id=${placed.widgetId} provider=${widgetInfo.provider}")
                        // v202 Item W (first render): the
                        // provider is told the footprint
                        // BEFORE the host view exists, so
                        // the RemoteViews it first delivers
                        // are composed for this box — a
                        // re-created view (posture change,
                        // process restart) never starts
                        // from the bind-time generic size.
                        // The update block below re-pushes
                        // the same size fractionally exact.
                        try {
                            val fw = reportedWidthDp.toInt()
                                .coerceAtLeast(1)
                            val fh = reportedHeightDp.toInt()
                                .coerceAtLeast(1)
                            val firstOptions =
                                AndroidBundle().apply {
                                    putInt(AppWidgetManager
                                        .OPTION_APPWIDGET_MIN_WIDTH, fw)
                                    putInt(AppWidgetManager
                                        .OPTION_APPWIDGET_MAX_WIDTH, fw)
                                    putInt(AppWidgetManager
                                        .OPTION_APPWIDGET_MIN_HEIGHT, fh)
                                    putInt(AppWidgetManager
                                        .OPTION_APPWIDGET_MAX_HEIGHT, fh)
                                }
                            AppWidgetManager.getInstance(ctx)
                                .updateAppWidgetOptions(
                                    placed.widgetId, firstOptions)
                        } catch (e: Exception) {
                            Log.w("Boo(k)",
                                "widget first-size push failed", e)
                        }
                        widgetHost.createView(ctx, placed.widgetId, widgetInfo).apply {
                            setAppWidget(placed.widgetId, widgetInfo)
                            (this as? BookWidgetHostView)?.apply {
                                interceptAll = editMode
                                onLongPress = { handleWidgetLongPress() }
                            }
                        }
                    },
                    update = { view ->
                        // v49: native touch interception FIRST,
                        // before the size early-return below —
                        // in page-edit/resize mode the widget's
                        // RemoteViews children must never see
                        // the touch stream (v48 click-through).
                        (view as? BookWidgetHostView)?.apply {
                            interceptAll = editMode || resizeMode
                            onLongPress = { handleWidgetLongPress() }
                        }
                        // v14 perf: only push options when the cell size
                        // actually changed (was every recomposition).
                        // v57: native view scale (pivot top-start,
                        // offset centres it). View transformation
                        // maps touches correctly at scale.
                        view.setPadding(0, 0, 0, 0)
                        view.clipToPadding = false
                        // v101: native squircle clip so the
                        // RemoteViews corners really cut
                        // (Compose clip alone can miss
                        // interop content). Radius matches
                        // the page-edit outline.
                        run {
                            val rPx = frameRadiusDp *
                                view.resources.displayMetrics.density
                            view.outlineProvider = object :
                                android.view.ViewOutlineProvider() {
                                override fun getOutline(
                                    v: android.view.View,
                                    outline: android.graphics.Outline) {
                                    outline.setRoundRect(0, 0,
                                        v.width, v.height, rPx)
                                }
                            }
                            view.clipToOutline = true
                        }
                        // v202 Item W: the host view is
                        // never scaled (the v73 child
                        // transform is gone with the
                        // distort layer).
                        view.scaleX = 1f
                        view.scaleY = 1f
                        // v61 (Barney: widget fills outer,
                        // mis-scaled inner): size key at
                        // 0.1dp precision so EVERY layout
                        // change (fold outer<->inner,
                        // portrait<->landscape, book<->full,
                        // grid, scale) re-pushes provider
                        // options at the current footprint —
                        // the provider must never keep the
                        // outer-screen size on the inner.
                        // v202 Item W: this re-tell IS the
                        // posture mechanism now — there is
                        // no scaling left to fake a size
                        // change with.
                        val sizeKey = nativeCols * 100000000L +
                            nativeRows * 1000000L +
                            placed.scalePct * 10000L +
                            (reportedWidthDp * 10).toInt() * 100L +
                            (reportedHeightDp * 10).toInt()
                        if (view.tag == sizeKey) return@AndroidView
                        view.tag = sizeKey
                        // Explicit min/max options at the
                        // FOOTPRINT — v202 Item W: the size
                        // the provider composes for is the
                        // size of the box it is laid out
                        // in (they were a divided "native"
                        // size until now, with the child
                        // scaled to fill the difference —
                        // the slicing mechanism the audit
                        // proved). v72's rule stands and is
                        // now exact by construction: never
                        // report a size larger than the
                        // host view actually is, and give
                        // updateAppWidgetSize the exact
                        // fractional footprint, not the
                        // truncated int, so provider layout
                        // matches host bounds to the dp.
                        val wDp = reportedWidthDp.toInt().coerceAtLeast(1)
                        val hDp = reportedHeightDp.toInt().coerceAtLeast(1)
                        val options = AndroidBundle().apply {
                            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, wDp)
                            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, wDp)
                            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, hDp)
                            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, hDp)
                        }
                        try {
                            AppWidgetManager.getInstance(context)
                                .updateAppWidgetOptions(placed.widgetId, options)
                            view.updateAppWidgetSize(options,
                                listOf(android.util.SizeF(
                                    reportedWidthDp, reportedHeightDp)))
                            // Rebind host bounds to the new
                            // footprint; the child fills it
                            // natively (BookWidgetHostView
                            // onViewAdded MATCH_PARENT).
                            view.requestLayout()
                        } catch (e: Exception) { Log.w("Boo(k)", "widget size update failed", e) }
                    })
                }
            }
            // v49 (Barney video): in page-edit mode widget
            // clicks are IGNORED and tap/long-press opens
            // widget editing. v48's detectTapGestures never
            // consumed the DOWN, so the interop widget view
            // underneath still got the native stream and
            // opened its app every time. This detector
            // consumes EVERY change in the Initial pass
            // (before Main/interop dispatch), and the host
            // view intercepts natively as the second lock.
            if (editMode && !resizeMode) Box(
                Modifier.fillMaxSize()
                    .border(2.dp, theme.accent.copy(alpha = .85f),
                        RoundedCornerShape(
                            frameRadiusDp.dp))
                    // v136: widget edit overlay as a
                    // labelled button; one-cell moves use
                    // the same exact-move the drag drop
                    // uses (blocked spans refuse).
                    .a11yButton(
                        label = tr("Edit or move widget"),
                        stateDescription = tr("Editing"),
                        onClickLabel = tr("Edit widget"),
                        customActions = buildList {
                            a11yGridMoveActions(originCol,
                                originRow,
                                (gridCols - placed.cols + 1)
                                    .coerceAtLeast(1),
                                (gridRows - placed.rows + 1)
                                    .coerceAtLeast(1))
                                .forEach { move ->
                                    val (dc, dr) = when (move) {
                                        A11yMove.Left -> -1 to 0
                                        A11yMove.Right -> 1 to 0
                                        A11yMove.Up -> 0 to -1
                                        else -> 0 to 1 }
                                    add(tr(when (move) {
                                        A11yMove.Left ->
                                            "Move left"
                                        A11yMove.Right ->
                                            "Move right"
                                        A11yMove.Up -> "Move up"
                                        else -> "Move down" })
                                        to {
                                        if (prefs.moveWidgetExact(
                                                placed.widgetId,
                                                placed.page,
                                                originCol + dc,
                                                originRow + dr,
                                                gridCols, gridRows))
                                            Haptics.dropSuccess()
                                        else Haptics.error()
                                        Unit })
                                }
                        }) { openWidgetEdit() }
                    .pointerInput(placed.widgetId, "editTap",
                        originCol, originRow, gridCols, gridRows) {
                        // v54 (Barney): long-press + drag moves
                        // the widget in the grid like an app,
                        // with the exact landing span lit on
                        // the page; tap (or long-press release
                        // without dragging) opens widget
                        // editing, Edit pill included.
                        awaitPointerEventScope {
                            while (true) {
                                val down = awaitPointerEvent(
                                    PointerEventPass.Initial).changes
                                    .firstOrNull { it.changedToDown() }
                                    ?: continue
                                down.consume()
                                InteractionGuard.claimEditDrag(true)
                                val downRoot = widgetRoot +
                                    down.position
                                val startTime = down.uptimeMillis
                                var lastTime = startTime
                                var pickedUp = false
                                var dragging = false
                                var accum = Offset.Zero
                                var rawAccum = Offset.Zero
                                var pickupRaw = Offset.Zero
                                while (true) {
                                    val remaining = (450L -
                                        (lastTime - startTime))
                                        .coerceAtLeast(1L)
                                    val ev = withTimeoutOrNull(remaining) {
                                        awaitPointerEvent(
                                            PointerEventPass.Initial) }
                                    if (ev == null) {
                                        if (!pickedUp &&
                                            !InteractionGuard
                                                .longPressSuppressed()) {
                                            pickedUp = true
                                            pickupRaw = rawAccum
                                            Haptics.pickup() }
                                        continue
                                    }
                                    ev.changes.forEach { it.consume() }
                                    val ch = ev.changes
                                        .firstOrNull { it.id == down.id }
                                        ?: break
                                    lastTime = ch.uptimeMillis
                                    // v55 ROOT CAUSE (Barney
                                    // video: widget drag does
                                    // not work): two faults.
                                    // (1) Drag required a 450ms
                                    // hold before moving; a
                                    // direct drag in page edit
                                    // just opened widget
                                    // editing on release.
                                    // (2) accum used local
                                    // positionChange() on the
                                    // MOVING widget box, so
                                    // deltas collapsed once it
                                    // followed the finger.
                                    // Now: direct drag in page
                                    // edit moves the widget
                                    // (tap still opens Edit,
                                    // long-press still picks
                                    // up), and accum is pure
                                    // root-coordinate maths
                                    // that cannot feed back.
                                    rawAccum = widgetRoot +
                                        moveOffset + ch.position -
                                        downRoot
                                    if (!dragging &&
                                        hypot(rawAccum.x,
                                            rawAccum.y) >
                                        viewConfiguration.touchSlop &&
                                        !InteractionGuard
                                            .pageSwiping) {
                                        dragging = true
                                        pickedUp = true
                                        moveDragging = true
                                        if (pickupRaw ==
                                            Offset.Zero)
                                            pickupRaw = rawAccum
                                        InteractionGuard
                                            .setIconDragging(true)
                                        InteractionGuard
                                            .updateWidgetEditing(
                                                true, placed.widgetId)
                                        Haptics.pickup()
                                    }
                                    accum = rawAccum - pickupRaw
                                    if (dragging) {
                                        // v61: ghost tracks the
                                        // finger exactly (raw
                                        // accum); subtracting the
                                        // pickup offset left the
                                        // ghost lagging the finger
                                        // and offset from the
                                        // landing highlight.
                                        beginWidgetSession(rawAccum,
                                            removeAware = false)
                                        break
                                    }
                                    if (ch.changedToUp() || !ch.pressed) {
                                        InteractionGuard.claimEditDrag(false)
                                        openWidgetEdit()
                                        break
                                    }
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.TopEnd) {
                // v103 (Dávid slab): narrow 1-cell
                // widget — "Edit" broke mid-word
                // (Edi/t) and blanked on denser
                // grids. Glyph-only pill in tiny
                // cells; label never wraps.
                Surface(shape = RoundedCornerShape(50),
                    color = theme.accent,
                    modifier = Modifier.padding(6.dp)) {
                    if (cellWidthDp * placed.cols < 64f)
                        Box(Modifier.size(26.dp),
                            contentAlignment =
                                Alignment.Center) {
                            DuoGlyph("widget",
                                theme.onAccent, 14.dp) }
                    else Text(tr("Edit"),
                        color = theme.onAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1, softWrap = false,
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 5.dp))
                }
            }
            if (resizeMode) {
                // v13: drag the widget body to move it — vertically to
                // reorder on the page, sideways past the edge to the
                // next/previous page, up into the remove zone to delete.
                Box(Modifier.fillMaxSize().pointerInput(placed.widgetId) {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitPointerEvent(PointerEventPass.Initial)
                                .changes.firstOrNull { it.changedToDown() } ?: continue
                            // v15 hard gate: in resize mode the widget
                            // owns every touch from down to up, consumed
                            // in the Initial pass, so no parent pull /
                            // pager / pinch detector can ever see a
                            // usable gesture from this pointer.
                            down.consume()
                            InteractionGuard.claimEditDrag(true)
                            // v55: root-coordinate accum (see
                            // edit detector root-cause note);
                            // v47's local positionChange
                            // accumulation collapsed once the
                            // widget followed the finger.
                            val downRoot = widgetRoot + down.position
                            var accum = Offset.Zero; var moved = false
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                ch.consume()
                                if (ch.changedToUp() || !ch.pressed) {
                                    InteractionGuard.claimEditDrag(false)
                                    endWidgetDrag()
                                    break
                                }
                                accum = widgetRoot + moveOffset +
                                    ch.position - downRoot
                                if (hypot(accum.x, accum.y) >
                                    viewConfiguration.touchSlop) {
                                    moved = true
                                    beginWidgetSession(accum,
                                        removeAware = true)
                                    break
                                }
                            }
                        }
                    }
                })
                // v120 (Barney): hand-slide drag sizing
                // handles removed — Width / Height
                // options in the single edit panel
                // below are the sizing control.
                // v17: edit bar lives in a screen-anchored frame at the
                // bottom (like page edit), in a Popup so it can never be
                // clipped by the widget/grid bounds — v16's in-widget bar
                // went out of bounds and trapped Barney in edit mode.
                // v47 (Barney): tailored size list — tap a
                // size instead of fighting drag handles.
                // Sizes come from the provider's own target /
                // min / max / resize mode, clamped to the
                // grid and the rows below the clock. The bar
                // also sits higher (-176dp) so it clears the
                // bottom dock and search pill (Pixel videos
                // showed it overlapping both).
                // v119: native widgets get granular
                // Width / Height rows (every cell), so a
                // widget can shrink one axis at a time;
                // Suggested keeps combined size chips.
                val sizeOptions = remember(info, gridCols, gridRows,
                    placed.page, nativeCols, nativeRows) {
                    val wi = info
                    if (isSuggestedWidget(placed.widgetId)) {
                        // v120: Suggested sizes exactly
                        // like native widgets — Width /
                        // Height rows, no combined chips.
                        val (sw, sh) = suggestedAxisOptions(
                            gridCols, gridRows,
                            nativeCols, nativeRows)
                        Triple(emptyList<Pair<Int, Int>>(),
                            sw, sh) }
                    else if (wi == null) Triple(
                        listOf(placed.cols to placed.rows),
                        emptyList<Int>(), emptyList<Int>())
                    else {
                        val (rawTc, rawTr) = widgetCells(wi)
                        // v103: target span scaled by
                        // grid density (provider cells
                        // are ~70dp; denser grid needs
                        // more slots for same size).
                        // Provider dp min/max below
                        // already divide by cell dp, so
                        // they stay truthful.
                        val tc = densityScaledSpan(
                            rawTc, cellWidthDp)
                        val tr = densityScaledSpan(
                            rawTr, cellHeightDp)
                        // v118: nearest, not ceil.
                        fun cells(dp: Int, cellDp: Float, fallback: Int) =
                            if (dp > 0) widgetCellsForDp(dp, cellDp)
                            else fallback
                        val minC = cells(maxOf(
                                wi.minResizeWidth, wi.minWidth),
                                cellWidthDp, 1)
                        val minR = cells(maxOf(
                                wi.minResizeHeight, wi.minHeight),
                                cellHeightDp, 1)
                        val maxC = cells(wi.maxResizeWidth,
                                cellWidthDp, gridCols)
                        val maxR = cells(wi.maxResizeHeight,
                                cellHeightDp, gridRows)
                        val resH = wi.resizeMode and
                                AppWidgetProviderInfo.RESIZE_HORIZONTAL != 0
                        val resV = wi.resizeMode and
                                AppWidgetProviderInfo.RESIZE_VERTICAL != 0
                        Triple(widgetSizeOptions(
                            targetCols = tc, targetRows = tr,
                            // v72: provider's declared minimum
                            // size counts too, not only its
                            // resize minimum — offering a span
                            // whose footprint is narrower than
                            // minWidth is how widget text ends
                            // up truncated ("64.5 GB / 1...").
                            minCols = minC, minRows = minR,
                            maxCols = maxC, maxRows = maxR,
                            gridCols = gridCols, gridRows = gridRows,
                            reservedTopRows =
                                prefs.clockReservedRows(placed.page),
                            resizeHorizontal = resH,
                            resizeVertical = resV),
                            widgetAxisOptions(tc, minC, maxC,
                                gridCols, resH),
                            widgetAxisOptions(tr, minR, maxR,
                                (gridRows - prefs
                                    .clockReservedRows(placed.page))
                                    .coerceAtLeast(1), resV))
                    }
                }
                // v58 (Barney): window-anchored, not widget-
                // anchored — a top-row widget used to put this
                // panel over the top toolbar/Done. Always
                // centred above the bottom dock/search, in
                // bounds, Done reachable.
                val popupBottomPx = with(density) { 176.dp.roundToPx() }
                // v74 (Barney video): scale panel extended
                // over the side dock (200% chip on top of
                // dock icons). Reserve the 92dp dock rail
                // on its side and cap the panel width to
                // the space beside it; chip rows scroll.
                // v102: reserve follows the EFFECTIVE dock
                // (inner portrait forces bottom), so the
                // panel never slides under the dock or
                // reserves a rail that is not there.
                val panelCfg = LocalConfiguration.current
                val effDock = effectiveDockPosition(
                    prefs.dockPosition,
                    panelCfg.smallestScreenWidthDp >= 600,
                    panelCfg.orientation ==
                        android.content.res.Configuration
                            .ORIENTATION_LANDSCAPE)
                val dockReserveDp = if (effDock !=
                    "bottom") 92 else 0
                val panelMaxDp = (LocalConfiguration.current
                    .screenWidthDp - dockReserveDp - 16)
                    .coerceAtLeast(240)
                val dockReservePx = with(density) {
                    dockReserveDp.dp.roundToPx() }
                val dockLeft = effDock == "left"
                // v120 (Barney video: Weekend +
                // Suggested panels stacked): the panel
                // renders ONLY for the widget holding
                // the single edit claim — composition
                // gate, not an effect that can lag a
                // frame behind the other panel.
                if (InteractionGuard.editingWidgetId ==
                        placed.widgetId)
                Popup(popupPositionProvider = object :
                    androidx.compose.ui.window.PopupPositionProvider {
                    override fun calculatePosition(
                        anchorBounds: androidx.compose.ui.unit.IntRect,
                        windowSize: androidx.compose.ui.unit.IntSize,
                        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                        popupContentSize: androidx.compose.ui.unit.IntSize
                    ): IntOffset {
                        val minX = if (dockLeft) dockReservePx else 0
                        val maxX = (windowSize.width -
                            popupContentSize.width -
                            if (dockLeft) 0 else dockReservePx)
                            .coerceAtLeast(minX)
                        val x = ((windowSize.width -
                            popupContentSize.width) / 2)
                            .coerceIn(minX, maxX)
                        val y = (windowSize.height -
                            popupContentSize.height - popupBottomPx)
                            .coerceIn(0, (windowSize.height -
                                popupContentSize.height)
                                .coerceAtLeast(0))
                        return IntOffset(x, y)
                    }
                }, onDismissRequest = {
                    // v108 (Barney): tap outside closes
                    // the edit bubble.
                    resizeMode = false
                    InteractionGuard.updateWidgetEditing(
                        false, placed.widgetId)
                }, properties = PopupProperties(
                    focusable = true,
                    dismissOnClickOutside = true)) {
                Surface(shape = RoundedCornerShape(28.dp), color = theme.sheetSolid, // v219 (T3-1b): opaque — theme.sheet is translucent in every scheme and the home/previous app bled through (the v175 capsule lesson); sheetSolid is the opaque sibling
                    shadowElevation = 12.dp,
                    modifier = Modifier.widthIn(max = panelMaxDp.dp)
                        .border(1.dp, theme.border, RoundedCornerShape(28.dp))) {
                  Column(Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement =
                          Arrangement.spacedBy(6.dp)) {
                    if (sizeOptions.second.isNotEmpty()) {
                    // v119 Width / Height rows.
                    Row(verticalAlignment =
                        Alignment.CenterVertically) {
                        Text(tr("Width"),
                            color = theme.onSheet,
                            fontSize = 13.sp, maxLines = 1,
                            softWrap = false,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .width(64.dp)
                                .padding(start = 10.dp))
                    Row(Modifier.horizontalScrollWithEdgeFade()
                        .padding(end = 10.dp),
                        horizontalArrangement =
                            Arrangement.spacedBy(6.dp)) {
                        sizeOptions.second.forEach { oc ->
                            DuoChip("$oc", oc == nativeCols) {
                                val fc = widgetScaledSpan(oc,
                                    placed.scalePct)
                                val fr = widgetScaledSpan(
                                    nativeRows, placed.scalePct)
                                previewCols = fc
                                previewRows = fr
                                prefs.resizeWidget(
                                    placed.widgetId, fc, fr,
                                    gridCols, gridRows,
                                    nativeCols = oc,
                                    nativeRows = nativeRows)
                                Haptics.pageSnap()
                            }
                        }
                    }
                    }
                    Row(verticalAlignment =
                        Alignment.CenterVertically) {
                        Text(tr("Height"),
                            color = theme.onSheet,
                            fontSize = 13.sp, maxLines = 1,
                            softWrap = false,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .width(64.dp)
                                .padding(start = 10.dp))
                    Row(Modifier.horizontalScrollWithEdgeFade()
                        .padding(end = 10.dp),
                        horizontalArrangement =
                            Arrangement.spacedBy(6.dp)) {
                        sizeOptions.third.forEach { orr ->
                            DuoChip("$orr", orr == nativeRows) {
                                val fc = widgetScaledSpan(
                                    nativeCols, placed.scalePct)
                                val fr = widgetScaledSpan(orr,
                                    placed.scalePct)
                                previewCols = fc
                                previewRows = fr
                                prefs.resizeWidget(
                                    placed.widgetId, fc, fr,
                                    gridCols, gridRows,
                                    nativeCols = nativeCols,
                                    nativeRows = orr)
                                Haptics.pageSnap()
                            }
                        }
                    }
                    }
                    } else {
                    Row(Modifier.horizontalScrollWithEdgeFade()
                        .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        sizeOptions.first.forEach { (oc, orr) ->
                            val selected = oc == nativeCols &&
                                orr == nativeRows
                            DuoChip("$oc\u00d7$orr", selected) {
                                val fc = widgetScaledSpan(oc,
                                    placed.scalePct)
                                val fr = widgetScaledSpan(orr,
                                    placed.scalePct)
                                previewCols = fc
                                previewRows = fr
                                prefs.resizeWidget(
                                    placed.widgetId, fc, fr,
                                    gridCols, gridRows,
                                    nativeCols = oc,
                                    nativeRows = orr)
                                Haptics.pageSnap()
                            }
                        }
                    }
                    }
                    // v57 (Barney): custom scale-up — a widget
                    // that only supports e.g. 1x2 can fill 2x4
                    // at 200%, visually bigger, same layout.
                    // v103: "Scale up" label fixed
                    // OUTSIDE the scroll row (it
                    // clipped to "ale up" when
                    // scrolled); chips inset + fade.
                    Row(verticalAlignment =
                        Alignment.CenterVertically) {
                        Text(tr("Scale"),
                            color = theme.onSheet,
                            fontSize = 13.sp, maxLines = 1,
                            softWrap = false,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .width(64.dp)
                                .padding(start = 10.dp))
                    Row(Modifier.horizontalScrollWithEdgeFade()
                        .padding(end = 10.dp),
                        horizontalArrangement =
                            Arrangement.spacedBy(6.dp),
                        verticalAlignment =
                            Alignment.CenterVertically) {
                        WIDGET_SCALE_OPTIONS.forEach { pct ->
                            DuoChip("$pct%",
                                pct == placed.scalePct) {
                                val ok = prefs.scaleWidget(
                                    placed.widgetId, pct,
                                    gridCols, gridRows)
                                if (ok) {
                                    val nc = nativeCols
                                    val nr = nativeRows
                                    previewCols = widgetScaledSpan(nc, pct)
                                    previewRows = widgetScaledSpan(nr, pct)
                                    Haptics.pageSnap()
                                } else Haptics.error()
                            }
                        }
                    }
                    }
                    // v119 (Dávid side dock): Done did
                    // not fit and Remove broke
                    // mid-word in the panel clamped
                    // clear of the dock. FlowRow wraps
                    // whole buttons to a second line;
                    // labels never break.
                    FlowRow(verticalArrangement =
                            Arrangement.Center,
                        horizontalArrangement =
                            Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(
                            horizontal = 6.dp, vertical = 2.dp)) {
                        Text(if (placed.scalePct > 100)
                                "${nativeCols}×$nativeRows · ${placed.scalePct}%"
                            else "${effCols}×$effRows",
                            color = theme.onSheet, fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp))
                        // v104 (Barney): Configure showed
                        // for the built-in Clock, dormant.
                        // Only a real widget whose provider
                        // configure activity actually
                        // exists and is launchable.
                        val configureOffered = remember(
                            placed.widgetId, info?.configure) {
                            val cfg = info?.configure
                            val act = cfg?.let {
                                try { context.packageManager
                                    .getActivityInfo(it, 0) }
                                catch (e: Exception) { null } }
                            widgetConfigureOffered(
                                placed.widgetId, cfg != null,
                                act?.enabled == true,
                                act?.exported == true) }
                        if (configureOffered)
                        TextButton(onClick = {
                            val cfg = info?.configure
                            if (cfg != null) try {
                                widgetConfigureLauncher.launch(
                                    Intent(AppWidgetManager
                                        .ACTION_APPWIDGET_CONFIGURE)
                                        .setComponent(cfg)
                                        .putExtra(AppWidgetManager
                                            .EXTRA_APPWIDGET_ID,
                                            placed.widgetId))
                            } catch (e: Exception) {
                                Log.w("Boo(k)",
                                    "widget configure " +
                                    "launch failed", e) }
                        }, contentPadding = PaddingValues(
                            horizontal = 8.dp)) {
                            Text(tr("Configure"),
                            color = theme.onSheet,
                            maxLines = 1, softWrap = false) }
                        TextButton(onClick = {
                            prefs.removeWidget(placed.widgetId)
                            try { widgetHost.deleteAppWidgetId(placed.widgetId) } catch (e: Exception) { }
                            resizeMode = false; InteractionGuard.updateWidgetEditing(false, placed.widgetId)
                        }, contentPadding = PaddingValues(
                            horizontal = 8.dp)) {
                            Text(tr("Remove"),
                            color = Color(0xFFFF9D97),
                            maxLines = 1, softWrap = false) }
                        Surface(shape = RoundedCornerShape(50), color = theme.accent,
                            modifier = Modifier.clickable {
                                prefs.resizeWidget(placed.widgetId, effCols, effRows,
                                    gridCols, gridRows)
                                resizeMode = false
                                InteractionGuard.updateWidgetEditing(false, placed.widgetId)
                            }) {
                            Text(tr("Done"), color = theme.onAccent,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1, softWrap = false,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                        }
                    }
                  }
                }
                }
            }
        }
    }
}

/** v15 widget previews (screenshot 8387: many previews missing, Gmail
 *  showed a GIANT stretched icon). Root causes: loadPreviewImage falls
 *  back to the app ICON when a provider ships no previewImage, and
 *  drawableToBitmap squashed everything into a square. Now, in order:
 *   1. previewLayout (API 31+) inflated in the provider's own package
 *      context and rendered to a bitmap at the widget's cell size;
 *   2. loadPreviewImage / previewImage drawable, ONLY when the provider
 *      actually declares a previewImage (never the icon fallback);
 *   3. null -> a generated fallback card (small icon + name + cell size).
 *  Real previews keep their aspect ratio; an icon is never stretched. */
/** [bitmap] is a REAL preview; null means use the generated fallback. */
class WidgetPreview(val bitmap: androidx.compose.ui.graphics.ImageBitmap?,
                    val icon: androidx.compose.ui.graphics.ImageBitmap?)
object WidgetPreviewCache {
    val cache = mutableMapOf<String, WidgetPreview?>()
}

/** Cell footprint: targetCellWidth/Height (API 31+) when declared,
 *  else estimated from the minimum size (~70dp per cell). */
fun widgetCells(info: AppWidgetProviderInfo): Pair<Int, Int> {
    val cols = if (info.targetCellWidth > 0) info.targetCellWidth
        else ((info.minWidth + 35) / 70).coerceIn(1, 6)
    val rows = if (info.targetCellHeight > 0) info.targetCellHeight
        else ((info.minHeight + 35) / 70).coerceIn(1, 6)
    return cols to rows
}

/** Draw [d] preserving aspect ratio, fitted inside maxW x maxH px. */
fun drawableToBitmapFit(d: android.graphics.drawable.Drawable?,
                        maxW: Int, maxH: Int): android.graphics.Bitmap? {
    if (d == null) return null
    var iw = d.intrinsicWidth; var ih = d.intrinsicHeight
    if (iw <= 0 || ih <= 0) { iw = maxW; ih = maxH }
    val scale = minOf(maxW.toFloat() / iw, maxH.toFloat() / ih, 3f)
    val w = (iw * scale).toInt().coerceIn(1, maxW)
    val h = (ih * scale).toInt().coerceIn(1, maxH)
    val bmp = android.graphics.Bitmap.createBitmap(
        w, h, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    d.setBounds(0, 0, w, h); d.draw(canvas)
    return bmp
}

/** Inflate the provider's previewLayout (API 31+) in its own package
 *  context so its resources/theme resolve, render at cell size. */
fun renderPreviewLayout(context: Context,
                        info: AppWidgetProviderInfo): android.graphics.Bitmap? {
    if (info.previewLayout == 0) return null
    return try {
        val pkgCtx = context.createPackageContext(info.provider.packageName,
            Context.CONTEXT_IGNORE_SECURITY or Context.CONTEXT_INCLUDE_CODE)
        val view = android.view.LayoutInflater.from(pkgCtx)
            .inflate(info.previewLayout, null)
        val (cols, rows) = widgetCells(info)
        val density = context.resources.displayMetrics.density
        val w = (cols * 84 * density).toInt().coerceIn(160, 900)
        val h = (rows * 84 * density).toInt().coerceIn(120, 640)
        view.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(w,
                android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(h,
                android.view.View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        val bmp = android.graphics.Bitmap.createBitmap(
            w, h, android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bmp))
        bmp
    } catch (e: Exception) { null }
}

fun loadWidgetPreview(context: Context,
                      info: AppWidgetProviderInfo): WidgetPreview? {
    val icon = try {
        drawableToBitmapFit(info.loadIcon(context, 192), 192, 192)
            ?.asImageBitmap()
    } catch (e: Exception) { null }
    // 1) previewLayout render.
    renderPreviewLayout(context, info)?.let {
        return WidgetPreview(it.asImageBitmap(), icon) }
    // 2) Declared preview image only — loadPreviewImage silently returns
    //    the app icon when previewImage == 0, which is exactly the giant
    //    Gmail icon from the screenshot, so guard on the declaration.
    if (info.previewImage != 0) {
        val density = context.resources.displayMetrics.densityDpi
        val d = try { info.loadPreviewImage(context, density) }
                catch (e: Exception) { null }
            ?: try {
                val res = context.packageManager
                    .getResourcesForApplication(info.provider.packageName)
                @Suppress("DEPRECATION") res.getDrawable(info.previewImage, null)
            } catch (e: Exception) { null }
        drawableToBitmapFit(d, 900, 640)?.let {
            return WidgetPreview(it.asImageBitmap(), icon) }
    }
    // 3) No real preview: generated fallback card in the row UI.
    return WidgetPreview(null, icon)
}

@Composable
fun WidgetPickerDialog(onPick: (AppWidgetProviderInfo) -> Unit,
                       onSystemPicker: () -> Unit, onDismiss: () -> Unit,
                       onPickSuggested: () -> Unit = {}) {
    // v8 own widget picker: provider known exactly, then allocate -> bind
    // (permission activity if needed) -> configure -> place.
    // v14: categorised BY APP (expandable sections) with widget PREVIEWS
    // (loadPreviewImage, falling back to the preview drawable / icon).
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var query by remember { mutableStateOf("") }
    val providers = remember {
        try {
            AppWidgetManager.getInstance(context).installedProviders
        } catch (e: Exception) { emptyList() }
    }
    val appLabelOf = remember(providers) {
        providers.associate { info ->
            info.provider.flattenToString() to try {
                val ai = context.packageManager
                    .getApplicationInfo(info.provider.packageName, 0)
                context.packageManager.getApplicationLabel(ai).toString()
            } catch (e: Exception) { info.provider.packageName }
        }
    }
    val q = query.trim().lowercase()
    val grouped = remember(providers, q) {
        providers.filter { info ->
            q.isEmpty() ||
                info.loadLabel(context.packageManager).lowercase().contains(q) ||
                (appLabelOf[info.provider.flattenToString()] ?: "").lowercase().contains(q)
        }.groupBy { appLabelOf[it.provider.flattenToString()] ?: it.provider.packageName }
            .toSortedMap(String.CASE_INSENSITIVE_ORDER)
    }
    var expandedApp by remember { mutableStateOf<String?>(null) }
    // v47: platform-default dialog width left the picker
    // (and its search bar) narrow and off to one side on
    // the Pixel inner screen; full width with margins.
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false)) {
        Surface(shape = RoundedCornerShape(30.dp), color = theme.sheetSolid,
            shadowElevation = 18.dp,
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = 18.dp)
                .border(1.dp, theme.border, RoundedCornerShape(30.dp))) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Add widget"), color = theme.onSheet, fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    // v136: 48dp target, same 34dp circle.
                    Box(Modifier.width(48.dp).height(34.dp)
                        .clickable { onDismiss() }
                        .a11yMergedButton(tr("Close")) {
                            onDismiss() },
                        contentAlignment = Alignment.CenterEnd) {
                        Surface(shape = CircleShape, color = theme.chipBg,
                            modifier = Modifier.size(34.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                DuoGlyph("close", theme.onSheet.copy(alpha = .8f), 16.dp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (grouped.isEmpty()) Text(tr("No widgets match."),
                    color = theme.onSheet.copy(alpha = .7f), fontSize = 14.sp)
                val widgetListState =
                    androidx.compose.foundation.lazy.rememberLazyListState()
                LazyColumn(state = widgetListState,
                    modifier = Modifier.heightIn(max = 460.dp)
                        .verticalScrollEdgeFade(widgetListState)) {
                    // v101 (Barney): built-in Suggested
                    // apps widget, first in the picker.
                    if (q.isEmpty() ||
                        tr("For now").lowercase().contains(q) ||
                        "for now".contains(q) ||
                        "suggested".contains(q)) item(
                        key = "book-suggested") {
                        Row(verticalAlignment =
                            Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onPickSuggested() }
                                .padding(horizontal = 10.dp,
                                    vertical = 11.dp)) {
                            Box(Modifier.size(38.dp)
                                .clip(currentIconShape())
                                .background(BookAiPurple
                                    .copy(alpha = .25f)),
                                contentAlignment =
                                    Alignment.Center) {
                                DuoGlyph("sparkle",
                                    BookAiPurple, 20.dp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(tr("For now"),
                                    color = theme.onSheet,
                                    fontSize = 16.sp,
                                    fontWeight =
                                        FontWeight.SemiBold,
                                    maxLines = 1)
                                Text("Boo(k) · 4×2",
                                    color = theme.onSheet
                                        .copy(alpha = .55f),
                                    fontSize = 12.sp)
                            }
                        }
                    }
                    grouped.forEach { (appLabel, infos) ->
                        item(key = "app-$appLabel") {
                            val expanded = q.isNotEmpty() || expandedApp == appLabel
                            Row(verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        expandedApp = if (expandedApp == appLabel) null else appLabel
                                    }
                                    .padding(horizontal = 10.dp, vertical = 11.dp)) {
                                val appIcon = remember(appLabel) {
                                    try {
                                        val pkg = infos.first().provider.packageName
                                        drawableToBitmap(context.packageManager
                                            .getApplicationIcon(pkg))?.asImageBitmap()
                                    } catch (e: Exception) { null }
                                }
                                if (appIcon != null) Image(appIcon, appLabel,
                                    Modifier.size(38.dp).clip(currentIconShape()))
                                else Box(Modifier.size(38.dp).clip(currentIconShape())
                                    .background(theme.iconBg), contentAlignment = Alignment.Center) {
                                    Text(appLabel.take(1), color = theme.onSheet,
                                        fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(appLabel, color = theme.onSheet, fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold, maxLines = 1,
                                        overflow = TextOverflow.Ellipsis)
                                    Text("${infos.size} " + tr(if (infos.size == 1) "widget" else "widgets"),
                                        color = theme.onSheet.copy(alpha = .55f), fontSize = 12.sp)
                                }
                                DuoGlyph(if (expanded) "chevronUp" else "chevronDown",
                                    theme.onSheet.copy(alpha = .6f), 18.dp)
                            }
                        }
                        if (q.isNotEmpty() || expandedApp == appLabel) {
                            items(infos, key = { it.provider.flattenToString() + it.profile }) { info ->
                                WidgetPickerRow(info, theme) { onPick(info) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                // Search at the bottom for reachability (design rule).
                OutlinedTextField(value = query, onValueChange = { query = it },
                    placeholder = { Text(tr("Search widgets"),
                        color = theme.onSheet.copy(alpha = .55f)) },
                    singleLine = true,
                    leadingIcon = { DuoGlyph("search",
                        theme.onSheet.copy(alpha = .7f), 19.dp) },
                    shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = theme.onSheet, unfocusedTextColor = theme.onSheet,
                        cursorColor = theme.onSheet,
                        focusedBorderColor = theme.onSheet.copy(alpha = .45f),
                        unfocusedBorderColor = theme.onSheet.copy(alpha = .25f),
                        focusedContainerColor = theme.onSheet.copy(alpha = .08f),
                        unfocusedContainerColor = theme.onSheet.copy(alpha = .08f)))
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onSystemPicker) {
                        Text(tr("System picker"), color = theme.link) }
                    TextButton(onClick = onDismiss) {
                        Text(tr("Cancel"), color = theme.onSheet) }
                }
            }
        }
    }
}

@Composable
fun WidgetPickerRow(info: AppWidgetProviderInfo, theme: DuoTheme, onPick: () -> Unit) {
    val context = LocalContext.current
    val label = remember(info.provider) { info.loadLabel(context.packageManager) }
    val cacheKey = info.provider.flattenToString()
    var preview by remember(cacheKey) {
        mutableStateOf(WidgetPreviewCache.cache[cacheKey]) }
    var loaded by remember(cacheKey) {
        mutableStateOf(cacheKey in WidgetPreviewCache.cache) }
    LaunchedEffect(cacheKey) {
        if (!loaded) {
            val result = withContext(Dispatchers.IO) {
                try { loadWidgetPreview(context, info) }
                catch (e: Exception) { WidgetPreview(null, null) }
            }
            WidgetPreviewCache.cache[cacheKey] = result
            preview = result; loaded = true
        }
    }
    val (cols, rows) = remember(info.provider) { widgetCells(info) }
    Column(Modifier.fillMaxWidth().padding(start = 22.dp, end = 6.dp, top = 4.dp, bottom = 8.dp)
        .clip(RoundedCornerShape(20.dp))
        .background(theme.chipBg)
        .border(1.dp, theme.border, RoundedCornerShape(20.dp))
        .clickable { onPick() }
        .padding(12.dp)
        .a11yMergedButton(a11yJoinDescription(listOf(
            label, "$cols\u00d7$rows " + tr("cells")))) {
            onPick() }) {
        // Preview area: real preview (previewLayout render or declared
        // preview image) fitted with aspect preserved; otherwise a
        // generated card — small icon, name, cell footprint on a dotted
        // cell grid. NEVER a giant stretched icon (screenshot 8387).
        Box(Modifier.fillMaxWidth().height(118.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(theme.onSheet.copy(alpha = .06f)),
            contentAlignment = Alignment.Center) {
            val bmp = preview?.bitmap
            when {
                bmp != null -> Image(bmp, null,
                    Modifier.fillMaxSize().padding(6.dp),
                    contentScale = ContentScale.Fit)
                !loaded -> Text("…", color = theme.onSheet.copy(alpha = .45f),
                    fontSize = 22.sp)
                else -> {
                    // Dotted cell grid behind the generated card.
                    Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                        val cw = size.width / cols; val ch = size.height / rows
                        for (c in 0..cols) for (r in 0..rows)
                            drawCircle(theme.onSheet.copy(alpha = .18f),
                                radius = 2.2f,
                                center = Offset(c * cw, r * ch))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 16.dp)) {
                        val icon = preview?.icon
                        if (icon != null) Image(icon, null,
                            Modifier.size(46.dp).clip(currentIconShape()),
                            contentScale = ContentScale.Fit)
                        else Box(Modifier.size(46.dp)
                            .clip(currentIconShape())
                            .background(theme.iconBg),
                            contentAlignment = Alignment.Center) {
                            Text(label.take(1), color = theme.onSheet,
                                fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(7.dp))
                        Text(label, color = theme.onSheet, fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                        Text("$cols×$rows " + tr("cells") + " · " + tr("min") + " ${info.minWidth}×${info.minHeight} dp",
                            color = theme.onSheet.copy(alpha = .55f),
                            fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, color = theme.onSheet, fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
                val desc = try { info.loadDescription(context)?.toString() }
                           catch (e: Exception) { null }
                Text(desc?.takeIf { it.isNotBlank() }
                    ?: "$cols×$rows " + tr("cells") + " · " +
                        tr("min") +
                        " ${info.minWidth}×${info.minHeight} dp",
                    color = theme.onSheet.copy(alpha = .55f), fontSize = 12.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Surface(shape = CircleShape, color = theme.accent,
                modifier = Modifier.size(32.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    DuoGlyph("plus", theme.onAccent, 16.dp)
                }
            }
        }
    }
}

/** v11 segmented Left/Right etc. — labelled choices, not a confusing
 *  on/off toggle for something that is not on/off (dock side). */
@Composable
fun DuoSegmented(options: List<Pair<String, String>>, selected: String,
                 modifier: Modifier = Modifier, onPick: (String) -> Unit) {
    val theme = LocalDuoTheme.current
    Surface(shape = RoundedCornerShape(50), color = theme.chipBg, modifier = modifier
        .border(1.dp, theme.border, RoundedCornerShape(50))) {
        Row(Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            options.forEach { (value, label) ->
                val sel = selected == value
                Surface(shape = RoundedCornerShape(50),
                    color = if (sel) theme.chipSelectedBg else Color.Transparent,
                    modifier = Modifier.clickable { onPick(value) }
                        .a11ySelectable(tr(label), sel) {
                            onPick(value) }) {
                    Text(tr(label), fontSize = 14.sp,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (sel) theme.chipSelectedFg else theme.onSheet,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
                }
            }
        }
    }
}

/** v24 dock-size numbers in round frames (wizard + Settings):
 *  equal circles, selected filled, instead of wide pill segments
 *  / uneven chips. */
@Composable
fun DockSizePicker(selected: Int, onPick: (Int) -> Unit) {
    val theme = LocalDuoTheme.current
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(vertical = 4.dp)) {
        (1..5).forEach { n ->
            val sel = selected == n
            val tint = bookTint(n.toString())
            Surface(shape = CircleShape,
                color = if (sel) tint else tint.copy(alpha = .18f),
                shadowElevation = if (sel) 6.dp else 2.dp,
                modifier = Modifier.size(40.dp).aspectRatio(1f)
                    .border(if (sel) 2.dp else 1.5.dp,
                        if (sel) tint else tint.copy(alpha = .65f),
                        CircleShape)
                    .clickable { if (!sel) Haptics.toggle(); onPick(n) }
                    .a11ySelectable(
                        tr("Dock size") + " $n", sel) {
                        if (!sel) Haptics.toggle()
                        onPick(n) }) {
                Box(contentAlignment = Alignment.Center) {
                    Text(n.toString(), fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (sel) Color.White else theme.onSheet)
                }
            }
        }
    }
}

/** v78 (Barney): Dock settings were crowded — nested
 *  collapsible sub-cards, one topic each, summary in
 *  the header so the closed state still informs. */
@Composable
fun DockSettingsSection(title: String, summary: String,
                        initiallyOpen: Boolean = false,
                        content: @Composable ColumnScope.() -> Unit) {
    val theme = LocalDuoTheme.current
    var open by remember(title) { mutableStateOf(initiallyOpen) }
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)
        .clip(RoundedCornerShape(18.dp))
        .background(theme.nestedSectionBg)
        .border(1.dp, theme.border, RoundedCornerShape(18.dp))
        // v92: open sections keep a real bottom inset
        // (was 2dp) so the last nested card never sits
        // against the section frame.
        .padding(start = 14.dp, end = 14.dp, top = 2.dp,
            bottom = if (open) 14.dp else 2.dp)) {
        Row(Modifier.fillMaxWidth()
            .clickable { open = !open }
            .padding(vertical = 11.dp)
            .a11yMergedButton(a11yJoinDescription(
                listOf(tr(title),
                    summary.takeIf { it.isNotBlank() }
                        ?.let { tr(it) })),
                stateDescription = tr(if (open) "Expanded"
                    else "Collapsed")) { open = !open },
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr(title), color = theme.onSheet,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold)
                if (summary.isNotBlank()) Text(tr(summary),
                    color = theme.onSheet.copy(alpha = .6f),
                    fontSize = 12.sp)
            }
            Text(if (open) "\u2303" else "\u2304",
                color = theme.onSheet.copy(alpha = .6f),
                fontSize = 14.sp)
        }
        if (open) content()
    }
}

/** v88 (Barney menu review): ONE section-heading
 *  style for every menu — 16sp SemiBold, same top
 *  spacing — instead of ad-hoc 15sp headings. */
@Composable
fun SettingSectionTitle(title: String) {
    Text(tr(title), color = LocalDuoTheme.current.onSheet,
        fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
}

/** v11 grouped settings card — tidy sections with a glyph header instead
 *  of one generic Material list. */
@Composable
fun SettingsCard(glyph: String, title: String, content: @Composable ColumnScope.() -> Unit) {
    val theme = LocalDuoTheme.current
    Surface(shape = RoundedCornerShape(24.dp), color = theme.chipBg,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            .border(1.dp, theme.border, RoundedCornerShape(24.dp))) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape,
                    color = settingsCategoryColour(when (glyph) {
                        "layout" -> "layout"; "dock" -> "dock"
                        "appearance" -> "appearance"; "news" -> "discover"
                        "gesture" -> "gestures"; "island" -> "island"
                        "search" -> "search"; "ai" -> "ai"
                        "wallpaper" -> "wallpaper"; else -> "about" }),
                    modifier = Modifier.size(30.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        DuoGlyph(when (glyph) {
                            "⌂" -> "about"; "▦" -> "layout"; "◧" -> "dock"
                            "✦" -> "appearance"; "◎", "◐", "◍" -> "news"
                            "↺" -> "refresh"; "↕" -> "gesture"
                            else -> glyph
                        }, Color.White, 17.dp)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(tr(title), color = theme.onSheet, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(4.dp))
            content()
        }
    }
}

/** v11 shared app picker (dock customisation + add-to-page). */
@Composable
fun AppPickerDialog(title: String, subtitle: String, apps: List<AppEntry>,
                    selectedKeys: List<String>, maxSelected: Int?,
                    onToggle: (AppEntry) -> Unit, onDismiss: () -> Unit,
                    extraLabel: String? = null, onExtra: (() -> Unit)? = null,
                    headerContent: (@Composable () -> Unit)? = null) {
    val theme = LocalDuoTheme.current
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val shown = remember(apps, query) { searchApps(apps, query) }
    AlertDialog(onDismissRequest = onDismiss, containerColor = theme.sheetSolid,
        titleContentColor = theme.onSheet, textContentColor = theme.onSheet,
        shape = RoundedCornerShape(28.dp),
        title = { Text(tr(title), fontWeight = FontWeight.SemiBold) },
        text = {
            // v16: fixed-height column with the list taking the slack.
            // v15 stacked subtitle + 430dp list + search field inside
            // the dialog's text area; the total overflowed and the
            // search field's outline drew across the last list row
            // (Barney's stray line on Add apps).
            Column(Modifier.heightIn(max = 560.dp)) {
                if (subtitle.isNotEmpty()) Text(tr(subtitle), fontSize = 13.sp, color = theme.onSheet.copy(alpha = .72f))
                if (headerContent != null) headerContent()
                Spacer(Modifier.height(12.dp))
                val pickerListState =
                    androidx.compose.foundation.lazy.rememberLazyListState()
                LazyColumn(state = pickerListState,
                    modifier = Modifier.weight(1f, fill = false)
                        .heightIn(max = 380.dp)
                        .verticalScrollEdgeFade(pickerListState)) {
                    items(shown, key = { appKey(it) }) { app ->
                        val selected = appKey(app) in selectedKeys
                        val order = selectedKeys.indexOf(appKey(app))
                        Row(verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (!selected && maxSelected != null && selectedKeys.size >= maxSelected) {
                                        Haptics.error()
                                        Toast.makeText(context,
                                            tr("Maximum") + " $maxSelected — " + tr("remove one first."),
                                            Toast.LENGTH_SHORT).show()
                                    } else onToggle(app)
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp)) {
                            val rowIcon = app.displayIcon(
                                LocalIconScope.current, "library")
                            if (rowIcon != null) Image(rowIcon, app.label,
                                Modifier.size(42.dp).clip(currentIconShape()))
                            else Box(Modifier.size(42.dp).clip(currentIconShape())
                                .background(theme.iconBg), contentAlignment = Alignment.Center) {
                                if (app.packageName == "folder")
                                    DuoGlyph("folder", theme.onSheet, 22.dp)
                                else Text(app.label.take(1), color = theme.onSheet, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(app.label, fontSize = 15.sp, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                                Text(tr(app.category), fontSize = 12.sp,
                                    color = theme.onSheet.copy(alpha = .6f))
                            }
                            Surface(shape = CircleShape,
                                color = if (selected) theme.accent else Color.Transparent,
                                modifier = Modifier.size(28.dp)
                                    .border(1.dp, theme.border, CircleShape)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(if (selected) "${order + 1}" else "+",
                                        color = if (selected) theme.onAccent else theme.onSheet,
                                        fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = query, onValueChange = { query = it },
                    placeholder = { Text(tr("Search apps"), color = theme.onSheet.copy(alpha = .55f)) },
                    shape = RoundedCornerShape(50), singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = theme.onSheet, unfocusedTextColor = theme.onSheet,
                        cursorColor = theme.onSheet,
                        focusedBorderColor = theme.onSheet.copy(alpha = .45f),
                        unfocusedBorderColor = theme.onSheet.copy(alpha = .25f),
                        focusedContainerColor = theme.onSheet.copy(alpha = .08f),
                        unfocusedContainerColor = theme.onSheet.copy(alpha = .08f)))
            }
        },
        confirmButton = {
            if (extraLabel != null && onExtra != null)
                TextButton(onClick = onExtra) { Text(tr(extraLabel), color = theme.link) }
        },
        dismissButton = { TextButton(onClick = onDismiss) {
            Text(tr("Done"), color = theme.onSheet) } })
}

fun isHomeRoleHeld(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= 29) {
        val rm = context.getSystemService(RoleManager::class.java)
        if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME))
            return rm.isRoleHeld(RoleManager.ROLE_HOME)
    }
    val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    return context.packageManager.resolveActivity(i, 0)
        ?.activityInfo?.packageName == context.packageName
}

/** Dock customisation picker (v11): up to 5 pinned, order = tap order. */
@Composable
fun DockPickerDialog(prefs: Prefs, apps: List<AppEntry>,
                     dock: List<AppEntry>,
                     // v120 (Barney): full-settings escape
                     // hatch from the page-edit Dock menu,
                     // deep-linked to Home screen > Dock.
                     onAllDockSettings: (() -> Unit)? = null,
                     onDismiss: () -> Unit) {
    val selected = prefs.dockKeys ?: dock.map { appKey(it) }.take(5)
    val withFolders = remember(apps, prefs.folders) {
        prefs.folders.map { prefs.folderEntry(it) } + apps }
    AppPickerDialog(
        title = "Customise dock",
        subtitle = "",
        apps = withFolders, selectedKeys = selected, maxSelected = 5,
        onToggle = { app ->
            val key = appKey(app)
            prefs.updateDockKeys(
                if (key in selected) selected - key else selected + key)
        },
        onDismiss = onDismiss,
        extraLabel = "Reset dock",
        onExtra = { prefs.resetDock(apps); onDismiss() },
        // v26 (Barney): icon-count option inside the Customise
        // dock window itself — round frames, same picker as
        // Settings/wizard. Smart fill tops up to this count.
        headerContent = {
            Spacer(Modifier.height(14.dp))
            Text(tr("Dock icons"), fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = LocalDuoTheme.current.onSheet)
            DockSizePicker(prefs.dockSize) { prefs.updateDockSize(it) }
            // v40 (Barney): dock position in the dock edit
            // quick menu too, not only in Settings.
            Spacer(Modifier.height(10.dp))
            Text(tr("Dock position"), fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = LocalDuoTheme.current.onSheet)
            Text(tr("Inner portrait always uses the bottom dock."),
                fontSize = 12.sp,
                color = LocalDuoTheme.current.onSheet
                    .copy(alpha = .68f),
                modifier = Modifier.padding(bottom = 8.dp))
            DuoSegmented(listOf("left" to "Left",
                "bottom" to "Bottom", "right" to "Right"),
                prefs.dockPosition) {
                prefs.updateDockPosition(it) }
            // v120 (Barney): this quick menu only covers
            // apps/count/position; name the way to the
            // rest plainly and deep-link straight there.
            Spacer(Modifier.height(14.dp))
            FlowRow(horizontalArrangement =
                    Arrangement.spacedBy(8.dp),
                verticalArrangement =
                    Arrangement.spacedBy(8.dp)) {
                DuoChip("Reset position & height", false) {
                    Haptics.toggle()
                    prefs.resetDockPositionAndHeight() }
                if (onAllDockSettings != null)
                    DuoChip("All dock settings", false) {
                        Haptics.toggle()
                        onAllDockSettings() }
            }
        })
}

/** Add-apps picker for a home page (v11 page edit mode). */
@Composable
fun AddAppsDialog(prefs: Prefs, apps: List<AppEntry>, page: Int,
                  onDismiss: () -> Unit) {
    val selected = prefs.pinnedApps.filter { it.page == page }.map { it.key }
    val withFolders = remember(apps, prefs.folders) {
        prefs.folders.map { prefs.folderEntry(it) } + apps }
    AppPickerDialog(
        title = "Add apps to page ${page + 1}",
        subtitle = "",
        apps = withFolders, selectedKeys = selected, maxSelected = null,
        onToggle = { app ->
            if (prefs.pinnedApps.any { it.key == appKey(app) })
                prefs.unpinKey(appKey(app))
            else prefs.pinKey(appKey(app), page)
        },
        onDismiss = onDismiss)
}

fun openHomeSettings(context: Context) {
    // Home settings across OEMs (incl. One UI). Launched from the
    // Activity context, no NEW_TASK.
    val candidates = listOf(
        Intent(Settings.ACTION_HOME_SETTINGS),
        Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS"),
        Intent(Settings.ACTION_SETTINGS)
    )
    for (i in candidates) {
        try { context.startActivity(i); return } catch (e: Exception) { }
    }
}

@Composable
fun SmallRoundButton(label: String, onClick: () -> Unit) {
    Surface(shape = CircleShape, color = LocalDuoTheme.current.chipBg,
        modifier = Modifier.size(48.dp).clickable { onClick() }
            .a11yMergedButton(
                if (label == "\u2039") tr("Back") else label) {
                onClick() }) {
        Box(contentAlignment = Alignment.Center) { Text(label, color = LocalDuoTheme.current.onSheet, fontSize = 18.sp) }
    }
}

@Composable
fun AppMenu(app: AppEntry, prefs: Prefs, currentUserPage: Int,
            dock: List<AppEntry> = emptyList(),
            apps: List<AppEntry> = emptyList(),
            onDismiss: () -> Unit) {
    // v14 modern app menu (was a plain AlertDialog with outlined buttons
    // — "looks outdated", Barnabas): translucent card, icon header,
    // shortcut rows, grouped actions with glyphs.
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    val pinnedHere = prefs.pinnedApps.firstOrNull { it.key == appKey(app) }
    var moveCategoryOpen by remember { mutableStateOf(false) }
    var intentFeedbackOpen by remember { mutableStateOf(false) }
    val inDock = dock.any { appKey(it) == appKey(app) }
    // App shortcuts (only queryable as default launcher; empty otherwise).
    val shortcuts = remember(app.packageName) {
        try {
            val la = context.getSystemService(android.content.pm.LauncherApps::class.java)
            if (la == null || !la.hasShortcutHostPermission()) emptyList()
            else la.getShortcuts(
                android.content.pm.LauncherApps.ShortcutQuery()
                    .setPackage(app.packageName)
                    .setQueryFlags(android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED),
                app.user) ?: emptyList()
        } catch (e: Exception) { emptyList() }
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(30.dp), color = theme.sheet,
            shadowElevation = 18.dp,
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)
                .border(1.dp, theme.border, RoundedCornerShape(30.dp))) {
            Column(Modifier.padding(18.dp)
                .verticalScrollWithEdgeFade()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val menuIcon = app.displayIcon(
                        LocalIconScope.current, "library")
                    if (menuIcon != null) Image(menuIcon, null,
                        Modifier.size(54.dp).clip(currentIconShape()))
                    else Box(Modifier.size(54.dp).clip(currentIconShape())
                        .background(theme.iconBg), contentAlignment = Alignment.Center) {
                        Text(app.label.take(1), color = theme.onSheet,
                            fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(app.label, color = theme.onSheet, fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                        Text(tr(app.category) + when {
                            pinnedHere != null -> "  ·  " + tr("page") +
                                " ${pinnedHere.page + 1}"
                            inDock -> "  ·  " + tr("in dock")
                            else -> ""
                        }, color = theme.onSheet.copy(alpha = .6f), fontSize = 13.sp)
                    }
                    // v136: 48dp target, same 34dp circle.
                    Box(Modifier.width(48.dp).height(34.dp)
                        .clickable { onDismiss() }
                        .a11yMergedButton(tr("Close")) {
                            onDismiss() },
                        contentAlignment = Alignment.CenterEnd) {
                        Surface(shape = CircleShape, color = theme.chipBg,
                            modifier = Modifier.size(34.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                DuoGlyph("close", theme.onSheet.copy(alpha = .8f), 16.dp)
                            }
                        }
                    }
                }
                if (shortcuts.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    shortcuts.take(4).forEach { sc ->
                        Row(verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(theme.chipBg)
                                .clickable {
                                    onDismiss()
                                    if (AppLockGate.isLockedPackage(
                                            context, sc.`package`))
                                        AppLockGate.pendingShortcut = sc
                                    else try {
                                        val la = context.getSystemService(
                                            android.content.pm.LauncherApps::class.java)
                                        la?.startShortcut(sc, null, null)
                                    } catch (e: Exception) { }
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .a11yMergedButton(
                                    sc.shortLabel?.toString()
                                        ?: sc.id) {
                                    onDismiss()
                                    if (AppLockGate.isLockedPackage(
                                            context, sc.`package`))
                                        AppLockGate.pendingShortcut = sc
                                    else try {
                                        val la = context.getSystemService(
                                            android.content.pm.LauncherApps::class.java)
                                        la?.startShortcut(sc, null, null)
                                    } catch (e: Exception) { }
                                }) {
                            DuoGlyph("ai", theme.link, 18.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(sc.shortLabel?.toString() ?: sc.id,
                                color = theme.onSheet, fontSize = 15.sp)
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                @Composable
                fun MenuRow(glyph: String, label: String, danger: Boolean = false,
                            subtitle: String? = null,
                            onClick: () -> Unit) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onClick() }
                            .padding(horizontal = 10.dp, vertical = 11.dp)
                            // v136: one merged stop per
                            // menu row (label + subtitle).
                            .a11yMergedButton(
                                a11yJoinDescription(listOf(
                                    tr(label),
                                    subtitle?.let { tr(it) }))) {
                                onClick() }) {
                        Surface(shape = CircleShape,
                            color = if (danger) Color(0xFFE5484D).copy(alpha = .16f)
                                    else theme.chipBg,
                            modifier = Modifier.size(34.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                DuoGlyph(glyph,
                                    if (danger) Color(0xFFFF9D97) else theme.onSheet, 17.dp)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(tr(label), fontSize = 15.sp,
                                color = if (danger) Color(0xFFFF9D97) else theme.onSheet)
                            if (subtitle != null) Text(tr(subtitle), fontSize = 12.sp,
                                color = theme.onSheet.copy(alpha = .6f))
                        }
                    }
                }
                if (popupWindowAvailableHere(context))
                MenuRow("layout", "Open as pop-up window",
                    subtitle = "Floating window where supported") {
                    onDismiss()
                    if (!launchAppPopup(context, app))
                        Toast.makeText(context,
                            tr("Pop-up window is not available right now"),
                            Toast.LENGTH_SHORT).show()
                }
                if (bubbleModeAvailable(
                        android.os.Build.MANUFACTURER,
                        android.os.Build.VERSION.SDK_INT))
                MenuRow("island", "App bubble",
                    subtitle = "Android only allows bubbles for notifications, not other apps") {
                    Toast.makeText(context,
                        tr("Android only allows bubbles for notifications, not other apps"),
                        Toast.LENGTH_LONG).show()
                }
                if (inDock) {
                    MenuRow("dock", "Remove from dock") {
                        prefs.removeFromDockShrink(app, dock); onDismiss()
                    }
                } else {
                    MenuRow("dock", "Add to dock") {
                        if (!prefs.addToDock(app, dock))
                            Toast.makeText(context, tr("Dock is full (5) — remove one first."),
                                Toast.LENGTH_SHORT).show()
                        else onDismiss()
                    }
                }
                if (pinnedHere == null) {
                    Text(tr("Pin to home page"), color = theme.onSheet.copy(alpha = .6f),
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 10.dp, top = 10.dp, bottom = 8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScrollWithEdgeFade()
                            .padding(start = 10.dp)) {
                        for (pg in 0 until prefs.userPageCount) {
                            // v22: no "(current)" / selected state
                            // here — this app is NOT pinned yet;
                            // "current" only meant the page being
                            // viewed and read as already pinned.
                            DuoChip("Page ${pg + 1}", false) {
                                prefs.pinApp(app, pg); onDismiss()
                                Toast.makeText(context,
                                    app.label + " " + tr("pinned to page") + " ${pg + 1}",
                                    Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                } else {
                    MenuRow("layout", "Unpin from home") {
                        prefs.unpinApp(app); onDismiss()
                    }
                    if (prefs.userPageCount > 1) {
                        Text(tr("Move to page"), color = theme.onSheet.copy(alpha = .6f),
                            fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 10.dp, top = 10.dp, bottom = 8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScrollWithEdgeFade()
                                .padding(start = 10.dp)) {
                            for (pg in 0 until prefs.userPageCount) {
                                if (pg != pinnedHere.page) DuoChip("Page ${pg + 1}", false) {
                                    prefs.movePinned(app, pg); onDismiss()
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(1.dp)
                    .background(theme.onSheet.copy(alpha = .10f)))
                Spacer(Modifier.height(8.dp))
                MenuRow("ai", "Why this?",
                    subtitle = "Not now, don't suggest, allow again") {
                    intentFeedbackOpen = true
                }
                // v63: override the automatic Library category.
                MenuRow("layout", "Move to category",
                    subtitle = if (appKey(app) in prefs.categoryOverrides)
                        app.category else "Automatic") {
                    moveCategoryOpen = true
                }
                if (prefs.isHidden(app)) {
                    MenuRow("eye", "Unhide app",
                        subtitle = "Show it in Library, search, dock and home again") {
                        prefs.unhideApp(app); onDismiss() }
                } else {
                    MenuRow("eyeOff", "Hide app…",
                        subtitle = "Library, search, dock and home") {
                        prefs.hideApp(app); onDismiss()
                        Toast.makeText(context,
                            app.label + " " + tr("hidden — long-press the App Library title to find it"),
                            Toast.LENGTH_LONG).show()
                    }
                }
                if (prefs.isAppLocked(app)) {
                    MenuRow("lock", "Unlock app",
                        subtitle = "Open without PIN again") {
                        prefs.setAppLocked(app, false)
                        onDismiss() }
                } else {
                    MenuRow("lock", "Lock app",
                        subtitle = "PIN / fingerprint to open") {
                        onDismiss()
                        if (prefs.hasHiddenPin)
                            prefs.setAppLocked(app, true)
                        else AppLockGate.setupForApp = app
                    }
                }
                MenuRow("about", "App info") {
                    val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${app.packageName}"))
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    try { context.startActivity(i) } catch (e: Exception) { }
                    onDismiss()
                }
                MenuRow("close", "Uninstall", danger = true) {
                    // v93: was ACTION_DELETE without
                    // REQUEST_DELETE_PACKAGES — silently
                    // refused, catch swallowed it.
                    if (!uninstallApp(context, app))
                        Toast.makeText(context,
                            tr("Uninstall is not available for this app"),
                            Toast.LENGTH_LONG).show()
                    onDismiss()
                }
            }
        }
    }
    if (moveCategoryOpen) MoveToCategoryDialog(app, prefs) {
        moveCategoryOpen = false; onDismiss() }
    if (intentFeedbackOpen) IntentFeedbackDialog(
        app, apps.ifEmpty { listOf(app) }) {
        intentFeedbackOpen = false; onDismiss() }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CategoryTile(category: String, inCat: List<AppEntry>, onOpen: () -> Unit, onLongPress: (AppEntry) -> Unit,
                 onIconDrop: (AppEntry, DragSource, Int, Offset, Float) -> DropResult =
                     { _, _, _, _, _ -> DropResult.Cancelled },
                 onDragStart: () -> Unit = {}, onDragMove: (Offset) -> Unit = {},
                 highlight: Boolean = false,
                 custom: CustomCategory? = null,
                 // v67: drag-ghost form — fully opaque tile/cells
                 // and a pill-backed label, so neighbours never
                 // show through the lifted tile (tileBg is 46%
                 // alpha in the default theme; see LibraryEdit.kt).
                 lifted: Boolean = false,
                 // v136: false under the Library-edit
                 // overlay, whose labelled edit node
                 // replaces tile + cells for TalkBack.
                 a11yEnabled: Boolean = true) {
    // iOS App Library proportions (v4): square tile, 2x2 LARGE icons filling it.
    // Top 3 cells launch their app directly; the 4th cell is a mini cluster of
    // the next apps and opens the category (or is the 4th app if there are
    // exactly 4). Category name sits below the tile. No empty card, no counts.
    val context = LocalContext.current
    val tileInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val tilePressed by tileInteraction.collectIsPressedAsState()
    val tileScale by animateFloatAsState(if (tilePressed) 0.94f else 1f, tween(140),
        label = "tilePress")
    val hostView = LocalView.current
    val theme = LocalDuoTheme.current
    val tileSurface = if (lifted)
        theme.tileBg.compositeOverOpaque(theme.sheetSolid)
        else theme.tileBg
    val cellSurface = if (lifted)
        theme.tileCellBg.compositeOverOpaque(tileSurface)
        else theme.tileCellBg
    Column(horizontalAlignment = Alignment.CenterHorizontally,
        modifier = if (a11yEnabled) Modifier
            else Modifier.a11yClear()) {
      Box {
        Surface(shape = RoundedCornerShape(26.dp), color = tileSurface,
            modifier = Modifier.aspectRatio(1f).fillMaxWidth().scale(tileScale)
                .frostedGlass(LocalDuoTheme.current, 26f)
                // v14 Suggested tile: subtle accent ring, same tile look.
                .border(if (highlight) 1.5.dp else 1.dp,
                    if (highlight) LocalDuoTheme.current.accent.copy(alpha = .85f)
                    else LocalDuoTheme.current.border,
                    RoundedCornerShape(26.dp))
                .clickable(interactionSource = tileInteraction, indication = null) { onOpen() }
                // v136: category as a labelled button;
                // the app cells inside are merged
                // boundaries, so they keep their own
                // stops under the clickable tile.
                .a11yButton(
                    label = if (custom != null) category
                        else if (category == "Suggested")
                            tr("For now") else tr(category),
                    stateDescription = a11yCountDescription(
                        inCat.size, tr("app"), tr("apps")),
                    onClickLabel = tr("Open category")) {
                    onOpen() }) {
            Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in 0..1) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (col in 0..1) {
                            val idx = row * 2 + col
                            Box(Modifier.weight(1f).fillMaxHeight()) {
                                when {
                                    idx < 3 || inCat.size == 4 -> {
                                        val app = inCat.getOrNull(idx)
                                        if (app != null) {
                                            // v14: drag straight from the tile
                                            // onto a page/dock; tap launches,
                                            // no-move long-press opens menu.
                                            var cellCenter by remember(app.packageName) { mutableStateOf(Offset.Zero) }
                                            var cellBounds by remember(app.packageName) {
                                                mutableStateOf<android.graphics.Rect?>(null) }
                                            var cellDrag by remember(app.packageName) { mutableStateOf(Offset.Zero) }
                                            // v20 longer-press: central ghost timer.
                                            Box(
                                            Modifier.fillMaxSize().clip(currentIconShape())
                                                .background(cellSurface)
                                                .onGloballyPositioned { coords ->
                                                    cellCenter = coords.positionInRoot() +
                                                        Offset(coords.size.width / 2f, coords.size.height / 2f)
                                                    val b = coords.boundsInWindow()
                                                    cellBounds = android.graphics.Rect(
                                                        b.left.toInt(), b.top.toInt(),
                                                        b.right.toInt(), b.bottom.toInt())
                                                }
                                                .pointerInput(app.packageName, app.className) {
                                                    detectTapGestures(onTap = {
                                                        if (System.currentTimeMillis() - IconDragGhost.menuFiredAt >= 1500L)
                                                            launchApp(context, app, hostView, cellBounds) })
                                                }
                                                .pointerInput(app.packageName, app.className, "libdrag") {
                                                    detectDragGesturesAfterLongPress(
                                                        onDragStart = {
                                                            // v55: not
                                                            // mid page-swipe.
                                                            if (!InteractionGuard
                                                                    .longPressSuppressed()) {
                                                                InteractionGuard.appLongPressAt =
                                                                    System.currentTimeMillis()
                                                                cellDrag = Offset.Zero
                                                                IconDragGhost.begin(app,
                                                                    DragSource.Library, -1,
                                                                    cellCenter, 60f,
                                                                    onMenu = { onLongPress(app) })
                                                                onDragStart()
                                                            }
                                                        },
                                                        onDragEnd = { cellDrag = Offset.Zero },
                                                        onDragCancel = { cellDrag = Offset.Zero },
                                                        onDrag = { change, amount ->
                                                            change.consume()
                                                            cellDrag += amount
                                                            IconDragGhost.move(cellCenter + cellDrag)
                                                        })
                                                }
                                                // v136: tile cell
                                                // app as labelled
                                                // button (tap
                                                // detector had no
                                                // semantics click).
                                                .a11yMergedButton(
                                                    label = app.label,
                                                    onClickLabel =
                                                        tr("Open") +
                                                            " " +
                                                            app.label,
                                                    onLongClickLabel =
                                                        tr("App options"),
                                                    onLongClick = {
                                                        onLongPress(app)
                                                    }) {
                                                    launchApp(context,
                                                        app, hostView,
                                                        cellBounds) },
                                            contentAlignment = Alignment.Center) {
                                            val tileIcon = displayIconOf(app)
                                            if (tileIcon != null) Image(tileIcon, null,
                                                Modifier.fillMaxSize().padding(
                                                    if (LocalIconShape.current ==
                                                        "squircle") 5.dp
                                                    else 0.dp)
                                                    .clip(currentIconShape()))
                                            else Text(app.label.take(1), color = LocalDuoTheme.current.homeText,
                                                fontSize = 26.sp, fontWeight = FontWeight.Bold,
                                                modifier = Modifier.a11yClear())
                                            }
                                        }
                                    }
                                    else -> {
                                        // Mini cluster: next 4 apps, tap opens category.
                                        // v103 (Dávid slab screenshot):
                                        // with <=3 apps the mini
                                        // cluster is EMPTY and its
                                        // cellSurface background
                                        // rendered a black square
                                        // slot. Empty slots are
                                        // invisible (transparent,
                                        // tile shows through);
                                        // only real apps get a
                                        // cell. Same tile serves
                                        // Suggested. Folder
                                        // previews already use
                                        // transparent spacers.
                                        val hasMini = inCat.size > 3
                                        Box(Modifier.fillMaxSize()
                                            .then(if (hasMini)
                                                Modifier.clip(
                                                    currentIconShape())
                                                    .background(
                                                        cellSurface)
                                                else Modifier)
                                            .a11yClear()
                                            .clickable { onOpen() }) {
                                            Column(Modifier.fillMaxSize().padding(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                inCat.drop(3).take(4).chunked(2).forEach { miniRow ->
                                                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        miniRow.forEach { app ->
                                                            Box(Modifier.weight(1f).fillMaxHeight(),
                                                                contentAlignment = Alignment.Center) {
                                                                val miniIcon = displayIconOf(app)
                                                                if (miniIcon != null) Image(miniIcon, null,
                                                                    Modifier.fillMaxSize().padding(
                                                                        if (LocalIconShape.current ==
                                                                            "squircle") 2.dp
                                                                        else 0.dp)
                                                                        .clip(currentIconShape()))
                                                                else Text(app.label.take(1), color = LocalDuoTheme.current.homeText,
                                                                    fontWeight = FontWeight.Bold,
                                                                    modifier = Modifier.a11yClear())
                                                            }
                                                        }
                                                        if (miniRow.size == 1) Spacer(Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (highlight) {
            // Sparkle badge, top-end corner of the Suggested tile.
            Surface(shape = CircleShape, color = LocalDuoTheme.current.accent,
                shadowElevation = 4.dp,
                modifier = Modifier.align(Alignment.TopEnd)
                    .offset(x = 5.dp, y = (-5).dp).size(24.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    DuoGlyph("sparkle", LocalDuoTheme.current.onAccent, 14.dp)
                }
            }
        }
      }
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            // v67: lifted (drag ghost) label rides on an opaque
            // pill so a neighbour's label sliding underneath can
            // never collide with it visually.
            modifier = if (lifted) Modifier.padding(top = 5.dp)
                .background(theme.sheetSolid.copy(alpha = 1f),
                    RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 2.dp)
                else Modifier.padding(top = 7.dp)) {
            // v65 (Barney): icon/colour optional, never
            // enforced — badge only when a glyph was chosen,
            // label tinted only when a colour was. The name
            // is user text, never translated.
            if (custom != null && custom.glyph.isNotEmpty()) {
                val badgeColour = customCategoryColourOrNull(custom)
                    ?: LocalDuoTheme.current.accent
                Surface(shape = CircleShape,
                    color = badgeColour.copy(alpha = .25f),
                    modifier = Modifier.size(20.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        DuoGlyph(custom.glyph, badgeColour, 12.dp)
                    }
                }
                Spacer(Modifier.width(6.dp))
            }
            Text(if (custom != null) category else if (category == "Suggested") tr("For now") else tr(category),
                color = custom?.let { customCategoryColourOrNull(it) }
                    ?: LocalDuoTheme.current.libraryLabelColor,
                fontSize = 15.sp,
                lineHeight = 20.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.a11yClear())
        }
    }
}


/** v10 fused library search. On the App Library page ONLY, there is no
 *  separate round search button and no reserved cutout: the dock
 *  system-search pill itself (G + magnifier, exactly where SearchDots sit
 *  on other pages) morphs — width, height and corner radius — into the
 *  library search bar, floating OVER the tiles. Collapsing morphs it back
 *  into the pill. With the keyboard open the bar floats directly above it
 *  and AppLibraryPage keeps results above the bar (the search-while-typing
 *  behaviour Barnabas liked in v9, kept). */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun FusedLibrarySearch(dotColour: Color = Color.Unspecified,
                       providerId: String = "google",
                       prefs: Prefs? = null,
                       expanded: Boolean, query: String, verticalPill: Boolean,
                       dockOnRight: Boolean,
                       collapsedBottomPadDp: Float = 25f,
                       collapsedSidePadDp: Float = -1f,
                       onExpandedChange: (Boolean) -> Unit,
                       onQueryChange: (String) -> Unit, onGoogleSearch: () -> Unit,
                       modifier: Modifier = Modifier) {
    val theme = LocalDuoTheme.current
    val provider = searchProviderOf(providerId)
    val density = LocalDensity.current
    val imeBottomDp = with(density) { WindowInsets.ime.getBottom(density).toDp() }
    val morph by animateFloatAsState(if (expanded) 1f else 0f,
        animationSpec = tween(340), label = "fusedLibrarySearchMorph")
    val searchFocus = remember { FocusRequester() }
    var optionsOpen by remember { mutableStateOf(false) }
    if (optionsOpen && prefs != null && !expanded)
        SearchOptionsDialog(prefs) { optionsOpen = false }
    val longPress: (() -> Unit)? =
        if (prefs != null) ({ Haptics.pickup()
            optionsOpen = true }) else null
    LaunchedEffect(expanded) {
        if (expanded) { delay(320); try { searchFocus.requestFocus() } catch (e: Exception) { } }
    }
    BoxWithConstraints(modifier) {
        // Collapsed = the SearchDots pill footprint in the dock corner.
        val pillW = if (verticalPill) 54.dp else 104.dp
        val pillH = if (verticalPill) 104.dp else 54.dp
        val sidePad = if (collapsedSidePadDp >= 0f) collapsedSidePadDp.dp else if (verticalPill) 19.dp else 8.dp // matches SearchDots exactly
        val targetW = maxWidth - sidePad - 16.dp
        val barW = pillW + (targetW - pillW) * morph
        val barH = pillH + (64.dp - pillH) * morph // 64: text field min height, bottom no longer chopped
        val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
        // v47: Pixel split keyboard / edge-to-edge IME
        // reporting left the expanded bar behind the
        // keyboard (screenshot 9097: keyboard open, no bar).
        // Pad for whatever part of the IME the window did
        // not shrink for — see librarySearchBottomPadDp.
        val imeTargetDp = with(density) {
            WindowInsets.imeAnimationTarget.getBottom(density).toDp() }
        val imeDp = maxOf(imeBottomDp, imeTargetDp)
        // v72: bottom-dock pad computed from the actual
        // dock height by the caller, so the collapsed
        // pill sits exactly where home SearchDots sit
        // (fixed 25dp only matched a 76dp dock).
        // v77: home position everywhere (bottom 6dp
        // bottom dock / 14dp side rail, from caller).
        val collapsedPad = collapsedBottomPadDp.dp
        // v62 ROOT CAUSE (Barney video: bar clipped behind the
        // keyboard, typed text a sliver): window shrink was
        // proxied as screenHeight - containerHeight, but this
        // container never spans the full screen (dock/top
        // reserves), so shrink was overestimated by those
        // reserves and the bar under-padded by the same amount.
        // Measure the container against its own no-IME height.
        var baselineHeightDp by remember {
            mutableFloatStateOf(0f) }
        if (imeDp.value <= 0f) baselineHeightDp = maxHeight.value
        val measuredShrinkDp = if (baselineHeightDp > 0f)
            (baselineHeightDp - maxHeight.value).coerceAtLeast(0f)
            else (screenHeightDp - maxHeight).value
                .coerceAtLeast(0f)
        val bottomPad = librarySearchBottomPadDp(
            collapsedPad.value, morph, imeDp.value,
            measuredShrinkDp).dp
        Box(Modifier.fillMaxSize().padding(
                start = if (dockOnRight) 0.dp else sidePad,
                end = if (dockOnRight) sidePad else 0.dp,
                bottom = bottomPad),
            contentAlignment = if (dockOnRight) Alignment.BottomEnd else Alignment.BottomStart) {
            val framelessCollapsed =
                prefs?.dockFrameless == true && morph < 0.05f
            Surface(shape = RoundedCornerShape(26.dp),
                color = if (framelessCollapsed) Color.Transparent
                    else if (morph < 0.05f) theme.dockBg
                    else theme.searchBarBg,
                shadowElevation = if (framelessCollapsed)
                    0.dp else 10.dp,
                modifier = Modifier.width(barW).height(barH)
                    .border(if (framelessCollapsed) 0.dp
                            else 1.5.dp,
                        if (framelessCollapsed) Color.Transparent
                        else if (morph < 0.05f) theme.border
                        else theme.accent.copy(alpha = .45f),
                        RoundedCornerShape(26.dp))
                    .then(if (framelessCollapsed) Modifier
                        else Modifier.frostedGlass(theme, 26f))) {
                if (morph < 0.35f) {
                    // The pill itself: G (Google search) + magnifier (expand
                    // into library search), same arrangement as SearchDots.
                    if (verticalPill) Column(Modifier.fillMaxSize().padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        SearchDot(provider.mark,
                if (provider.id == "google")
                    Color.White.copy(alpha = .92f)
                else provider.brand,
                if (provider.id == "google")
                    Color(0xFF4285F4) else Color.White,
                onLongClick = longPress,
                description = tr("Search with") + " " +
                    provider.name) {
                onGoogleSearch() }
                        SearchDot("\u2315", if (dotColour == Color.Unspecified) bookTint("Sort") else dotColour, Color.White, onLongClick = longPress,
            description = tr("Search apps")) {
            onExpandedChange(true) }
                    } else Row(Modifier.fillMaxSize().padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        SearchDot(provider.mark,
                if (provider.id == "google")
                    Color.White.copy(alpha = .92f)
                else provider.brand,
                if (provider.id == "google")
                    Color(0xFF4285F4) else Color.White,
                onLongClick = longPress,
                description = tr("Search with") + " " +
                    provider.name) {
                onGoogleSearch() }
                        SearchDot("\u2315", if (dotColour == Color.Unspecified) bookTint("Sort") else dotColour, Color.White, onLongClick = longPress,
            description = tr("Search apps")) {
            onExpandedChange(true) }
                    }
                } else {
                    OutlinedTextField(value = query,
                        onValueChange = onQueryChange,
                        placeholder = { Text(tr("Search apps"), color = theme.onSheet.copy(alpha = .6f)) },
                        shape = RoundedCornerShape(50), singleLine = true,
                        leadingIcon = { Text("\u2315", color = theme.onSheet.copy(alpha = .8f), fontSize = 18.sp) },
                        trailingIcon = {
                            TextButton(onClick = { onExpandedChange(false); onQueryChange("") }) {
                                Text(tr("Close"), color = theme.onSheet)
                            }
                        },
                        modifier = Modifier.fillMaxSize().focusRequester(searchFocus),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = theme.onSheet, unfocusedTextColor = theme.onSheet,
                            cursorColor = theme.onSheet,
                            focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent))
                }
            }
        }
    }
}


/** v23 Hidden apps tile: same square category proportions, blank
 *  placeholder cells imitating the hidden apps (count only). */
@Composable
fun HiddenCategoryTile(count: Int, onOpen: () -> Unit) {
    val theme = LocalDuoTheme.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(shape = RoundedCornerShape(26.dp), color = theme.tileBg,
            modifier = Modifier.aspectRatio(1f).fillMaxWidth()
                .border(1.dp, theme.border, RoundedCornerShape(26.dp))
                .frostedGlass(theme, 26f)
                .clickable { onOpen() }
                .a11yMergedButton(tr("Hidden apps"),
                    stateDescription = a11yCountDescription(
                        count, tr("app"), tr("apps"))) {
                    onOpen() }) {
            Column(Modifier.fillMaxSize().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in 0..1) {
                    Row(Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (col in 0..1) {
                            val idx = row * 2 + col
                            Box(Modifier.weight(1f).fillMaxHeight()
                                .clip(RoundedCornerShape(18.dp))
                                .background(theme.tileCellBg),
                                contentAlignment = Alignment.Center) {
                                when {
                                    idx < 3 || count == 4 -> if (idx < count)
                                        DuoGlyph("eyeOff",
                                            theme.homeDim.copy(alpha = .55f), 26.dp)
                                    count > 3 -> {
                                        // mini cluster of blanks
                                        Column(Modifier.fillMaxSize().padding(6.dp),
                                            verticalArrangement =
                                                Arrangement.spacedBy(4.dp)) {
                                            (0..1).forEach { mr ->
                                                Row(Modifier.weight(1f),
                                                    horizontalArrangement =
                                                        Arrangement.spacedBy(4.dp)) {
                                                    (0..1).forEach { mc ->
                                                        Box(Modifier.weight(1f)
                                                            .fillMaxHeight()
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(theme.tileBg))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(tr("Hidden apps"), color = theme.libraryLabelColor, fontSize = 15.sp,
            lineHeight = 20.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 7.dp)
                .a11yClear())
    }
}

@Composable
fun AppLibraryPage(apps: List<AppEntry>, prefs: Prefs, onLongPress: (AppEntry) -> Unit,
                   bottomInsetDp: Int = 34, startInsetDp: Int = 0, endInsetDp: Int = 0,
                   topPadDp: Float = 16f,
                   searchExpanded: Boolean = false, query: String = "",
                   onQueryChange: (String) -> Unit = {},
                   onSearchExpandedChange: (Boolean) -> Unit = {},
                   inner: Boolean = true,
                   onIconDrop: (AppEntry, DragSource, Int, Offset, Float) -> DropResult =
                       { _, _, _, _, _ -> DropResult.Cancelled },
                   onLibraryDragStart: () -> Unit = {},
                   onLibraryDragMove: (Offset) -> Unit = {},
                   onHiddenApps: () -> Unit = {},
                   hiddenCount: Int = 0,
                   onClose: (() -> Unit)? = null) {
    // v55 icon scope: the Library is a non-home surface.
    CompositionLocalProvider(LocalIconSurface provides "library") {
        AppLibraryPageInner(apps, prefs, onLongPress, bottomInsetDp,
            startInsetDp, endInsetDp, topPadDp, searchExpanded, query,
            onQueryChange, onSearchExpandedChange, inner, onIconDrop,
            onLibraryDragStart, onLibraryDragMove, onHiddenApps,
            hiddenCount, onClose)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppLibraryPageInner(apps: List<AppEntry>, prefs: Prefs, onLongPress: (AppEntry) -> Unit,
                   bottomInsetDp: Int = 34, startInsetDp: Int = 0, endInsetDp: Int = 0,
                   topPadDp: Float = 16f,
                   searchExpanded: Boolean = false, query: String = "",
                   onQueryChange: (String) -> Unit = {},
                   onSearchExpandedChange: (Boolean) -> Unit = {},
                   inner: Boolean = true,
                   onIconDrop: (AppEntry, DragSource, Int, Offset, Float) -> DropResult =
                       { _, _, _, _, _ -> DropResult.Cancelled },
                   onLibraryDragStart: () -> Unit = {},
                   onLibraryDragMove: (Offset) -> Unit = {},
                   onHiddenApps: () -> Unit = {},
                   hiddenCount: Int = 0,
                   onClose: (() -> Unit)? = null) {
    // iOS App Library as the right-hand page: square auto-categorised tiles;
    // tap cluster/tile to expand a category.
    // v9 search: the bar OVERLAYS the library (floating, translucent, morphs
    // out of the round button) — v8 reserved a cutout row for it in the
    // column, which looked broken, and with the keyboard open the app list
    // was pushed off the top. Now the content column only shrinks its
    // bottom padding by (keyboard + bar) so results stay visible above the
    // bar, which itself floats directly above the keyboard.
    // v10: search state is hoisted to HomeScreen — the trigger/bar is the
    // fused dock search icon (FusedLibrarySearch), not a button in here.
    // v55: hoisted so returning from hidden apps restores
    // the category that was open; LibraryReset still clears
    // it when genuinely leaving the Library.
    var openCategory by LibraryUiState::openCategory
    // v64: Library edit mode, same trigger/affordances as
    // page edit. Category tweaks (reorder, add, remove,
    // sort) live here; outside edit tiles only open/launch.
    var libraryEdit by LibraryUiState::editing
    // v29: leaving the Library (home/back/page turn) resets it
    // to the start — category list, not the opened category.
    LaunchedEffect(LibraryReset.tick) {
        if (LibraryReset.tick > 0) {
            openCategory = null; libraryEdit = false
        }
    }
    val q = query.trim().lowercase()
    LaunchedEffect(query) {
        if (query.isNotEmpty()) {
            openCategory = null; libraryEdit = false
        }
    }
    // No dock/search pill while editing (search rule, v63);
    // opening search leaves edit first.
    LaunchedEffect(searchExpanded) {
        if (searchExpanded) libraryEdit = false
    }
    BackHandler(enabled = searchExpanded) { onSearchExpandedChange(false); onQueryChange("") }
    BackHandler(enabled = !searchExpanded && openCategory != null) { openCategory = null }
    // Back exits Library edit before leaving the Library
    // (registered last, so it wins over the root handler).
    BackHandler(enabled = libraryEdit && !searchExpanded &&
        openCategory == null) { libraryEdit = false }
    val libTheme = LocalDuoTheme.current
    BoxWithConstraints(Modifier.fillMaxSize()
        // v118 (light scheme, dark wallpaper):
        // real sheet backdrop so dark labels/white
        // tiles sit on the sheet surface, not the
        // wallpaper. Dark schemes: alpha 0, the
        // home-matching wallpaper look unchanged.
        .background(Brush.verticalGradient(listOf(
            libTheme.sheetSolid.copy(alpha =
                librarySheetBackdropAlpha(libTheme.isLight)),
            libTheme.sheetSolid.copy(alpha =
                librarySheetBackdropAlpha(libTheme.isLight)))))) {
        // v5: outer screen (2 columns, ~160dp tiles) is "perfect" per
        // Barnabas, so keep that tile size everywhere: columns from width /
        // target tile width. Inner portrait ~4, inner landscape ~5-6.
        val contentWidth = maxWidth - startInsetDp.dp - endInsetDp.dp
        val libraryMaxHeight = maxHeight
        // v34 (Barney): category height vs dock height differed
        // outer vs inner; he likes the OUTER version, so inner
        // now uses the outer target tile width too (148dp) —
        // one proportion everywhere, columns from width only.
        val tileColumns = libraryTileColumns(contentWidth.value)
        val gridColumns = (contentWidth.value / 96).toInt().coerceIn(4, 9)
        val libCtx0 = LocalContext.current
        // v26 sorts: apps inside categories + categories themselves
        // (alpha / recent / most used; categories also custom drag
        // order). Recent = usage-stats foreground order + Boo(k)
        // launches; most used = Boo(k) launch counts. Unknown apps
        // fall back to alphabetical. Suggested keeps habit order,
        // pinned first; Hidden pinned last.
        var recentOrder by remember(apps) {
            mutableStateOf<List<String>>(emptyList()) }
        LaunchedEffect(apps, prefs.categorySort, prefs.categoryOrderSort) {
            if (prefs.categorySort == "recent" ||
                prefs.categoryOrderSort == "recent")
                recentOrder = withContext(Dispatchers.IO) {
                    (usageStatsRecentPackages(libCtx0, 200) +
                        RecentApps.localPackages).distinct() }
        }
        val launchCounts = remember(apps, prefs.categorySort,
            prefs.categoryOrderSort) {
            RecentApps.counts(libCtx0, "launchCounts") }
        val searchBoosts = remember(apps,
            SuggestionRefresh.tick) {
            IntentStore.searchBoosts(libCtx0, apps) }
        fun sortApps(list: List<AppEntry>): List<AppEntry> =
            when (prefs.categorySort) {
                "recent" -> list.sortedWith(compareBy(
                    { recentOrder.indexOf(it.packageName)
                        .let { i -> if (i < 0) Int.MAX_VALUE else i } },
                    { it.label.lowercase() }))
                "mostUsed" -> list.sortedWith(compareByDescending<AppEntry> {
                    launchCounts[it.packageName] ?: 0 }
                    .thenBy { it.label.lowercase() })
                "installed" -> list.sortedWith(
                    compareByDescending<AppEntry> { it.installedAt }
                        .thenBy { it.label.lowercase() })
                else -> list.sortedBy { it.label.lowercase() }
            }
        val grouped = remember(apps, prefs.categorySort, recentOrder,
            launchCounts) {
            apps.groupBy { it.category }
                .mapValues { (_, v) -> sortApps(v) } }
        var sortMenuOpen by remember { mutableStateOf(false) } // v27
        // v35 (Barney): leaving the Library (home/back reset)
        // returns the sort menu to its button state.
        LaunchedEffect(LibraryReset.tick) {
            if (LibraryReset.tick > 0) sortMenuOpen = false }
        // v14 Suggested smart folder: habit-ranked apps (usage stats +
        // Boo(k) launches + same-time-of-day boost, same engine as
        // smart dock fill), computed off the main thread. Falls back to
        // recent launches, then the first apps, so the tile never sits
        // empty on a fresh install.
        val libContext = LocalContext.current
        var suggested by remember(apps) { mutableStateOf<List<AppEntry>>(emptyList()) }
        LaunchedEffect(apps, SuggestionRefresh.tick) {
            // v15 perf: pager prefetch composes the Library early;
            // defer the usage-stats ranking off the swipe path.
            delay(300)
            suggested = withContext(Dispatchers.IO) {
                val ranked = smartDockFill(libContext, apps, emptyList(), 12)
                if (ranked.size >= 4) ranked
                else {
                    val suppressed =
                        IntentStore.suppressedPackages(libContext)
                    (ranked + apps.filter { a ->
                        a.packageName !in suppressed &&
                        ranked.none {
                            it.packageName == a.packageName } })
                        .take(12)
                }
            }
        }
        val density = LocalDensity.current
        val imeBottomDp = with(density) { WindowInsets.ime.getBottom(density).toDp() }
        // v62: only the IME part the window did NOT shrink for
        // needs padding (same measured-baseline fix as the
        // search bar). Padding the full IME on a shrunk window
        // halved the results viewport, so row two sat dimmed
        // in the bottom fade behind the keyboard.
        var libBaselineDp by remember { mutableFloatStateOf(0f) }
        if (imeBottomDp.value <= 0f)
            libBaselineDp = libraryMaxHeight.value
        val libShrinkDp = if (libBaselineDp > 0f)
            (libBaselineDp - libraryMaxHeight.value)
                .coerceAtLeast(0f) else 0f
        val effectiveImeDp = (imeBottomDp.value - libShrinkDp)
            .coerceAtLeast(0f).dp
        Column(Modifier.fillMaxSize()
            // v34: outer-screen side padding (26dp) everywhere.
            // v119 (Dávid narrow slab): title
            // truncated to "App ..." — side padding
            // and title size shrink on narrow
            // content so the full title fits beside
            // Edit/Sort/close.
            .padding(start = (if (contentWidth.value < 360f)
                    16.dp else 26.dp) + startInsetDp.dp,
                end = (if (contentWidth.value < 360f)
                    16.dp else 26.dp) + endInsetDp.dp,
                top = topPadDp.dp,
                // v10 genuine overlay: NO reserved cutout band — tiles run
                // under the floating fused bar (grid has bottom content
                // padding so the last row can scroll clear).
                // v11: with the keyboard open, EVERYTHING above the bar
                // (tiles/results, and the dock via HomeScreen) shrinks /
                // rides up above bar+keyboard, exactly like the search
                // results already did — nothing hides behind the keyboard.
                // v33 (Barney): Library fades at its edges and
                // NEVER goes behind the dock — the whole
                // content viewport ends above the bottom
                // dock/search pill (bottomInsetDp), instead of
                // tiles scrolling underneath it with a fade.
                bottom = if (searchExpanded) effectiveImeDp + 84.dp
                    else bottomInsetDp.dp)) {
            // v22: no visible Hidden-apps button at all (the v21
            // eye glyph was, in Barney's words, ridiculous).
            // Long-pressing the App Library title opens Hidden
            // apps — discoverable, nothing on show. Also in
            // Settings -> Hidden apps.
            // v34: fixed 38dp title row so the category frame
            // top is exactly LIBRARY_FRAME_TOP_DP on all screens;
            // outer title size (20sp) everywhere.
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
                    .height(38.dp)) {
                Text(tr(openCategory ?: "App Library"),
                    color = LocalDuoTheme.current.libraryLabelColor,
                    fontSize = when {
                        contentWidth.value < 320f -> 15.sp
                        contentWidth.value < 380f -> 17.sp
                        onClose != null -> 18.sp
                        else -> 20.sp },
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                        // v136: title is a heading; on the
                        // category list it also carries the
                        // hidden-apps long-press as a
                        // labelled custom action (visual
                        // tap still does nothing).
                        .then(if (openCategory == null)
                            Modifier.combinedClickable(
                                onClick = {},
                                onLongClick = {
                                    Haptics.pickup()
                                    onHiddenApps()
                                }).a11yButton(
                                label = tr("App Library"),
                                onClickLabel =
                                    tr("Hidden apps"),
                                customActions = listOf(
                                    tr("Hidden apps") to {
                                        Haptics.pickup()
                                        onHiddenApps()
                                        Unit }),
                                onLongClickLabel =
                                    tr("Hidden apps"),
                                onLongClick = {
                                    Haptics.pickup()
                                    onHiddenApps() }) {
                                Haptics.pickup()
                                onHiddenApps() }
                            else Modifier.a11yHeading(
                                tr(openCategory ?: ""))))
                // v27: sorting lives behind this button — the
                // always-on chip rows ate too much Library space.
                // v64: Edit chip beside it (long-press empty
                // Library space is the page-edit-style trigger;
                // the chip makes the mode discoverable). In
                // edit the chip becomes Done, Sort moves to
                // the edit toolbar.
                if (q.isEmpty() && openCategory == null) {
                    if (libraryEdit) DuoChip("Done", true) {
                        libraryEdit = false; Haptics.toggle() }
                    else {
                        DuoChip("Edit", false) {
                            Haptics.editMode()
                            sortMenuOpen = false
                            libraryEdit = true }
                        Spacer(Modifier.width(6.dp))
                        DuoChip("Sort", sortMenuOpen) {
                            sortMenuOpen = !sortMenuOpen
                            Haptics.toggle() }
                    }
                } else if (q.isEmpty()) DuoChip("Sort", sortMenuOpen) {
                    sortMenuOpen = !sortMenuOpen; Haptics.toggle() }
                // v103 (Barney): overlay X sits in the
                // header row, right of Edit/Sort — never
                // covering text/content in a corner.
                if (onClose != null) {
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.size(38.dp)
                        .clip(CircleShape)
                        .background(LocalDuoTheme.current
                            .onSheet.copy(alpha = .14f))
                        .clickable { onClose() }
                        .a11yMergedButton(tr("Close")) {
                            onClose() },
                        contentAlignment = Alignment.Center) {
                        DuoGlyph("close",
                            LocalDuoTheme.current.onSheet,
                            16.dp) }
                }
            }
            if (libraryEdit && q.isEmpty() && openCategory == null)
                Text(tr("Long-press and drag to reorder") + " · " +
                    tr("Long-press an app and choose Move to category."),
                    color = LocalDuoTheme.current.libraryDimColor,
                    fontSize = 12.sp, maxLines = 2,
                    modifier = Modifier.padding(bottom = 8.dp))
            if (q.isEmpty() && sortMenuOpen && !libraryEdit) {
                // v26 sort options (apps in categories; categories
                // themselves incl. custom drag order).
                // v28 (Barney): if the ribbon fits, show it whole
                // with NO fade; fade the start only once the user
                // has actually scrolled it away, and the end only
                // while more sits beyond it.
                val appsSortScroll = rememberLibraryScrollState()
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                        .horizontalScrollEdgeFade(appsSortScroll)
                        .horizontalScroll(appsSortScroll)) {
                    Text(tr("Apps"), color = LocalDuoTheme.current.libraryDimColor,
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.width(64.dp))
                    listOf("alpha" to "A–Z", "recent" to "Recent",
                        "mostUsed" to "Most used",
                        "installed" to "Recently installed").forEach { (id, label) ->
                        DuoChip(label, prefs.categorySort == id) {
                            prefs.updateCategorySort(id); Haptics.toggle() }
                    }
                }
                val catsSortScroll = rememberLibraryScrollState()
                if (openCategory == null) Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(bottom = 10.dp)
                        .horizontalScrollEdgeFade(catsSortScroll)
                        .horizontalScroll(catsSortScroll)) {
                    Text(tr("Categories"), color = LocalDuoTheme.current.libraryDimColor,
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, softWrap = false,
                        modifier = Modifier.width(76.dp))
                    listOf("manual" to "Custom", "alpha" to "A–Z",
                        "recent" to "Recent",
                        "mostUsed" to "Most used",
                        "installed" to "Recently installed").forEach { (id, label) ->
                        DuoChip(label, prefs.categoryOrderSort == id) {
                            prefs.updateCategoryOrderSort(id)
                            Haptics.toggle() }
                    }
                }
            }
            when {
                q.isNotEmpty() -> {
                    val results = remember(apps, query, searchBoosts) {
                        searchApps(apps, query, usage = searchBoosts) }
                    if (results.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center) {
                        Text(tr("No apps match") + " \u201c${query.trim()}\u201d.", color = LocalDuoTheme.current.libraryDimColor,
                            fontSize = 14.sp)
                    } else Column(Modifier.weight(1f)) {
                        Text("${results.size} " + tr(if (results.size == 1) "result" else "results"),
                            color = LocalDuoTheme.current.libraryDimColor, fontSize = 13.sp,
                            modifier = Modifier.padding(bottom = 4.dp))
                        AppGrid(results, columns = gridColumns, showLabels = true,
                            onLongPress = onLongPress, modifier = Modifier.weight(1f),
                            onIconDrop = onIconDrop, onDragStart = onLibraryDragStart,
                            onDragMove = onLibraryDragMove,
                            forceFadeBottom = false,
                            // v62: bar space already reserved by
                            // the column; 72dp here forced a
                            // phantom scroll + bottom fade over
                            // fully-visible results.
                            bottomPaddingDp = 16,
                            resetScrollKey = query)
                    }
                }
                else -> {
                    // v13: category opens with the tile expanding into
                    // the category grid (scale + fade, shared-element
                    // feel); closing shrinks back to the tiles.
                    // v15 perf: direct switch (AnimatedContent composed
                    // tiles + category grid together every transition).
                    Box(Modifier.weight(1f)) {
                        val cat = openCategory
                        // v17: folder/category-style open animation —
                        // the grid scales/fades in like a tile expanding.
                        val catAnim = remember(cat) { Animatable(0f) }
                        LaunchedEffect(cat) { catAnim.snapTo(0f); catAnim.animateTo(1f, tween(260)) }
                        if (cat != null) Column(Modifier.fillMaxSize()
                            .graphicsLayer {
                                val t = catAnim.value
                                scaleX = 0.94f + 0.06f * t; scaleY = 0.94f + 0.06f * t
                                alpha = t
                                transformOrigin = TransformOrigin(0.5f, 0.35f)
                            }) {
                            TextButton(onClick = { openCategory = null }) {
                                Text(tr("\u2039 All categories"),
                                    color = LocalDuoTheme.current.libraryLabelColor) }
                            if (cat != "Suggested" &&
                                grouped[cat].isNullOrEmpty()) {
                                Text(tr("No apps here yet."),
                                    color = LocalDuoTheme.current.libraryLabelColor,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(
                                        start = 16.dp, top = 8.dp))
                                Text(tr("Long-press an app and choose Move to category."),
                                    color = LocalDuoTheme.current.libraryDimColor,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(
                                        start = 16.dp, top = 4.dp,
                                        bottom = 8.dp))
                            }
                            if (cat == "Suggested" &&
                                prefs.intentShowReasons &&
                                prefs.intentEngineEnabled &&
                                prefs.intentPausedUntil <=
                                    System.currentTimeMillis() &&
                                suggested.isNotEmpty()) {
                                var reason by remember(suggested,
                                    SuggestionRefresh.tick) {
                                    mutableStateOf<String?>(null) }
                                LaunchedEffect(suggested,
                                    SuggestionRefresh.tick) {
                                    reason = withContext(Dispatchers.IO) {
                                        IntentStore.rankingFor(
                                            libContext,
                                            suggested.first(), apps)
                                            ?.let { IntentStore
                                                .reasonText(it, apps) } }
                                }
                                reason?.let {
                                    Text(it,
                                        color = LocalDuoTheme.current
                                            .libraryDimColor,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(
                                            start = 16.dp, bottom = 6.dp))
                                }
                            }
                            AppGrid(if (cat == "Suggested") suggested
                                    else grouped[cat] ?: emptyList(),
                                columns = gridColumns, showLabels = prefs.showLabels,
                                onLongPress = onLongPress,
                                modifier = Modifier.weight(1f),
                                onIconDrop = onIconDrop, onDragStart = onLibraryDragStart,
                                onDragMove = onLibraryDragMove,
                                forceFadeBottom = false,
                                // v120: leaving resets scroll
                                // top. v129: category change
                                // also starts at top.
                                resetScrollKey =
                                    "$cat/${LibraryReset.tick}",
                            bottomPaddingDp = 72)
                        } else {
                            val customNames = prefs.customCategories
                                .map { it.name }
                            val presentCats = prefs.allCategoryNames()
                                .filter { c ->
                                    grouped[c]?.isNotEmpty() == true ||
                                        c in customNames }
                            val cats = when (prefs.categoryOrderSort) {
                                "alpha" -> presentCats.sorted()
                                "recent" -> presentCats.sortedWith(
                                    compareBy({ c ->
                                        grouped[c].orEmpty().minOfOrNull { a ->
                                            recentOrder.indexOf(a.packageName)
                                                .let { if (it < 0)
                                                    Int.MAX_VALUE else it } }
                                            ?: Int.MAX_VALUE },
                                        { it }))
                                "mostUsed" -> presentCats.sortedWith(
                                    compareByDescending<String> { c ->
                                        grouped[c].orEmpty().sumOf { a ->
                                            launchCounts[a.packageName] ?: 0 } }
                                        .thenBy { it })
                                "installed" -> presentCats.sortedWith(
                                    compareByDescending<String> { c ->
                                        grouped[c].orEmpty()
                                            .maxOfOrNull { it.installedAt } ?: 0L }
                                        .thenBy { it })
                                else -> {
                                    // Custom drag order; new
                                    // categories append in default
                                    // order.
                                    val ordered = prefs.categoryOrder
                                        .filter { it in presentCats }
                                    ordered + presentCats.filter {
                                        it !in ordered }
                                }
                            }
                            // v64: Library edit mode (Barney:
                            // category drag glitched — see
                            // LibraryEdit.kt root cause). Order
                            // is local while editing/dragging
                            // and persists once on drop.
                            val gridState =
                                rememberLibraryGridState()
                            // v120 (Barney): leaving the Library
                            // returns it to scroll top for the
                            // next open, like the category/edit/
                            // sort reset — the pager keeps this
                            // grid composed, so its scroll
                            // survived the page turn before.
                            // v129 (Barney: still at the
                            // bottom after updating in
                            // v128): the grid state is
                            // now non-saveable (see
                            // rememberLibraryGridState),
                            // so no pre-update scroll is
                            // restored at all — first
                            // open starts at index 0 by
                            // construction, whenever the
                            // inventory lands.
                            LaunchedEffect(LibraryReset.tick) {
                                if (LibraryReset.tick > 0)
                                    gridState.scrollToItem(0) }
                            val canScroll by remember {
                                derivedStateOf { gridState.canScrollForward ||
                                    gridState.canScrollBackward } }
                            var editOrder by remember {
                                mutableStateOf<List<String>>(emptyList()) }
                            var dragCat by remember {
                                mutableStateOf<String?>(null) }
                            var ghostTopLeft by remember {
                                mutableStateOf(Offset.Zero) }
                            var ghostSizePx by remember {
                                mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
                            // v66: finger position inside the
                            // tile at pickup (root coords);
                            // ghost = fingerRoot - this, so
                            // the placeholder re-slotting can
                            // never corrupt the ghost centre.
                            var pickupOffset by remember {
                                mutableStateOf(Offset.Zero) }
                            var containerBounds by remember {
                                mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
                            // v186: fixed grid snapshot at
                            // pickup (page-edit method).
                            var dragGridOrigin by remember {
                                mutableStateOf(Offset.Zero) }
                            var dragGridPitch by remember {
                                mutableStateOf(Offset.Zero) }
                            var dragGridOffsetCells by remember {
                                mutableIntStateOf(0) }
                            val tileBounds = remember {
                                mutableMapOf<String,
                                    androidx.compose.ui.geometry.Rect>() }
                            var edgeScrollDir by remember {
                                mutableIntStateOf(0) }
                            // v67: one uniform dim over the whole
                            // grid while a category drags, so the
                            // opaque ghost pops and neighbours stop
                            // reading as unevenly washed (translucent
                            // tiles over a swirly wallpaper, Barney's
                            // 06:51 video). Animates in/out once per
                            // drag; no per-tile flicker as the
                            // placeholder moves.
                            val gridDragAlpha by animateFloatAsState(
                                if (dragCat != null) 0.82f else 1f,
                                tween(180), label = "gridDragAlpha")
                            var creatingCat by remember {
                                mutableStateOf(false) }
                            var editingCat by remember {
                                mutableStateOf<CustomCategory?>(null) }
                            var deletingCat by remember {
                                mutableStateOf<CustomCategory?>(null) }
                            val libCtx = LocalContext.current
                            // v187 (Barney video 24 Dec 22:46:
                            // drag nicer, category still does
                            // not stay; Categories already on
                            // Custom): seed edit order ONLY on
                            // entering edit. The old effect
                            // also ran on every cats change
                            // after drop, overwriting the
                            // just-dropped editOrder with the
                            // derived order - if that derived
                            // order lagged the drop write, the
                            // tile snapped back. Add/delete/
                            // rename merge via displayCats.
                            LaunchedEffect(libraryEdit) {
                                if (libraryEdit && dragCat == null)
                                    editOrder = cats
                            }
                            val displayCats = if (libraryEdit)
                                categoryDisplayOrder(
                                    editOrder, cats)
                                else cats
                            val displayCatsNow by androidx.compose.runtime
                                .rememberUpdatedState(displayCats)
                            // v66: one reorder decision, called
                            // on every drag move AND on every
                            // edge-auto-scroll step, so holding
                            // the ghost at the edge re-slots as
                            // rows scroll under it. Ghost centre
                            // and slot centres are both root
                            // coordinates (tileBounds), Suggested
                            // pinned outside editOrder.
                            val checkCategoryReorder: () -> Unit = {
                                val c = dragCat
                                if (c != null && ghostSizePx.width > 0) {
                                    val centre = ghostTopLeft + Offset(
                                        ghostSizePx.width / 2f,
                                        ghostSizePx.height / 2f)
                                    val order = editOrder
                                    val cur = order.indexOf(c)
                                    val target =
                                        categoryGridTargetIndex(
                                            centre,
                                            dragGridOrigin.x,
                                            dragGridOrigin.y,
                                            dragGridPitch.x,
                                            dragGridPitch.y,
                                            tileColumns,
                                            order.size,
                                            dragGridOffsetCells)
                                    if (target >= 0 && target != cur &&
                                        cur >= 0) {
                                        val newOrder = order
                                            .toMutableList().also {
                                                it.removeAt(cur)
                                                it.add(target, c) }
                                        editOrder = newOrder
                                        // v187: persist LIVE on
                                        // every re-slot, Custom
                                        // forced - sorting can
                                        // never put it back and
                                        // drop/cancel timing
                                        // cannot lose the order.
                                        prefs.updateCategoryOrder(
                                            newOrder)
                                        if (prefs.categoryOrderSort !=
                                            "manual")
                                            prefs.updateCategoryOrderSort(
                                                "manual")
                                        Haptics.hover()
                                    }
                                }
                            }
                            // Edge auto-scroll while dragging a
                            // category (only runs mid-drag).
                            LaunchedEffect(dragCat, edgeScrollDir) {
                                if (dragCat != null &&
                                    edgeScrollDir != 0) {
                                    while (true) {
                                        gridState.scrollBy(
                                            edgeScrollDir * 14f)
                                        dragGridOrigin =
                                            dragGridOrigin.copy(
                                                y = dragGridOrigin.y -
                                                    edgeScrollDir * 14f)
                                        checkCategoryReorder()
                                        delay(16)
                                    }
                                }
                            }
                            // v60: fit-or-scroll (see
                            // libraryFittedTileWidth): inner
                            // landscape tiles shrink slightly
                            // so all rows + labels fit; no
                            // half-clipped label at rest.
                            val fittedTileW = libraryFittedTileWidth(
                                contentWidth.value,
                                libraryMaxHeight.value - topPadDp - 50f -
                                    (if (searchExpanded) 84f
                                     else bottomInsetDp.toFloat()) -
                                    // v65: hint band only while
                                    // editing (bottom toolbar
                                    // removed at Barney's ask).
                                    (if (libraryEdit) 48f else 0f),
                                // v62: count Suggested even
                                // before its async ranking lands;
                                // the fitted tile width jumping
                                // mid-scroll relaid the grid out
                                // under the finger (ghosting).
                                1 + cats.size +
                                    (if (hiddenCount > 0) 1 else 0) +
                                    (if (libraryEdit) 1 else 0),
                                tileColumns)
                            val categoryEdgeScrollPx =
                                with(LocalDensity.current) {
                                    70.dp.toPx() }
                            Column(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f).fillMaxWidth()
                                .onGloballyPositioned {
                                    containerBounds = it.boundsInRoot() }
                                // Same trigger as page edit:
                                // long-press (or pinch, per the
                                // Edit gesture setting) on the
                                // Library. Title long-press
                                // (hidden apps) is outside this
                                // box and untouched.
                                .libraryEditLongPress(
                                    enabled = !libraryEdit &&
                                        editGestureLongPressEnabled(
                                            prefs.editGesture)) {
                                    Haptics.editMode()
                                    sortMenuOpen = false
                                    libraryEdit = true
                                }
                                .homePinchEdit(prefs.editGesture,
                                    libraryEdit) {
                                    Haptics.editMode()
                                    sortMenuOpen = false
                                    libraryEdit = true
                                }
                                // v183: category drag owned
                                // by this non-moving
                                // container (see
                                // LibraryEdit.kt) - the
                                // per-tile gesture flipped
                                // the placeholder back.
                                .categoryContainerEditGesture(
                                    enabled = libraryEdit,
                                    tileBounds = { tileBounds },
                                    customNames = {
                                        prefs.customCategories
                                            .map { it.name }
                                            .toSet() },
                                    onTap = { c ->
                                        val custom = prefs
                                            .customCategories
                                            .firstOrNull {
                                                it.name == c }
                                        if (custom != null)
                                            editingCat = custom
                                        else Toast.makeText(
                                            libCtx,
                                            tr("Built-in categories can't be deleted."),
                                            Toast.LENGTH_SHORT)
                                            .show() },
                                    onDragStart = { c, root ->
                                        val b = tileBounds[c]
                                        if (b != null) {
                                            editOrder =
                                                displayCatsNow
                                            // v187: Custom order
                                            // from pickup, seeded
                                            // with exactly what is
                                            // on screen so forcing
                                            // manual cannot jump
                                            // the grid or undo
                                            // the drag afterwards.
                                            prefs.updateCategoryOrder(
                                                displayCatsNow)
                                            if (prefs.categoryOrderSort !=
                                                "manual")
                                                prefs.updateCategoryOrderSort(
                                                    "manual")
                                            dragCat = c
                                            ghostTopLeft =
                                                b.topLeft
                                            pickupOffset =
                                                root - b.topLeft
                                            ghostSizePx =
                                                androidx.compose.ui.unit.IntSize(
                                                    b.width.toInt(),
                                                    b.height.toInt())
                                            // v186 snapshot fixed
                                            // grid (page edit).
                                            val firstCat =
                                                displayCatsNow
                                                    .firstOrNull()
                                            val fb = firstCat?.let {
                                                tileBounds[it] }
                                            if (fb != null) {
                                                val spacingPx =
                                                    16f * libCtx
                                                        .resources
                                                        .displayMetrics
                                                        .density
                                                val pitchX =
                                                    fb.width +
                                                        spacingPx
                                                val pitchY =
                                                    fb.height +
                                                        spacingPx
                                                val offCells =
                                                    if (suggested
                                                        .isNotEmpty())
                                                        1 else 0
                                                dragGridPitch =
                                                    Offset(pitchX,
                                                        pitchY)
                                                dragGridOffsetCells =
                                                    offCells
                                                dragGridOrigin =
                                                    Offset(
                                                        fb.left -
                                                            (offCells %
                                                                tileColumns) *
                                                                pitchX,
                                                        fb.top -
                                                            (offCells /
                                                                tileColumns) *
                                                                pitchY)
                                            }
                                            InteractionGuard
                                                .setIconDragging(true)
                                            Haptics.pickup()
                                        } },
                                    onDrag = { root ->
                                        ghostTopLeft =
                                            root - pickupOffset
                                        checkCategoryReorder()
                                        val centre =
                                            ghostTopLeft + Offset(
                                                ghostSizePx.width / 2f,
                                                ghostSizePx.height / 2f)
                                        val cb =
                                            containerBounds
                                        edgeScrollDir =
                                            if (cb == null) 0
                                            else when {
                                                centre.y <
                                                    cb.top +
                                                    categoryEdgeScrollPx -> -1
                                                centre.y >
                                                    cb.bottom -
                                                    categoryEdgeScrollPx -> 1
                                                else -> 0
                                            } },
                                    onDragEnd = {
                                        if (dragCat != null) {
                                            prefs.updateCategoryOrder(
                                                editOrder)
                                            if (prefs.categoryOrderSort !=
                                                "manual")
                                                prefs.updateCategoryOrderSort(
                                                    "manual")
                                            dragCat = null
                                            edgeScrollDir = 0
                                            InteractionGuard
                                                .setIconDragging(false)
                                            Haptics.dropSuccess()
                                        } },
                                    onDragCancel = {
                                        if (dragCat != null) {
                                            // v187: a cancelled
                                            // pointer (changedToUp
                                            // false) must not undo
                                            // a visible reorder -
                                            // keep + persist it.
                                            prefs.updateCategoryOrder(
                                                editOrder)
                                            if (prefs.categoryOrderSort !=
                                                "manual")
                                                prefs.updateCategoryOrderSort(
                                                    "manual")
                                            dragCat = null
                                            edgeScrollDir = 0
                                            InteractionGuard
                                                .setIconDragging(false)
                                        } })) {
                            LazyVerticalGrid(columns = GridCells.Fixed(tileColumns),
                                state = gridState,
                                // v17: no pointless scrolling when every
                                // tile already fits on screen.
                                // v64: never scroll under a
                                // category drag.
                                userScrollEnabled = canScroll &&
                                    dragCat == null,
                                // v53: fade ramps with distance
                                // past each edge — beginning not
                                // faded until scrolled, end not
                                // faded once fully in.
                                modifier = (if (fittedTileW != null)
                                    Modifier.fillMaxHeight()
                                        .width((tileColumns *
                                            fittedTileW + 16f *
                                            (tileColumns - 1)).dp)
                                        .align(Alignment.TopCenter)
                                    else Modifier.fillMaxSize())
                                    .graphicsLayer { alpha = gridDragAlpha }
                                    .verticalScrollEdgeFade(gridState,
                                        fadeDp = 56f,
                                        bottomFadeDp = 76f),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                contentPadding = PaddingValues(
                                    top = 10.dp,
                                    bottom = if (fittedTileW != null)
                                        16.dp else 72.dp)) {
                                // v65 ROOT CAUSE of edit-mode
                                // scroll ghosting (Barney video:
                                // Finance/Travel rows over
                                // Suggested/Social, labels
                                // doubled): animateItem placement
                                // animation ran on EVERY layout
                                // change, so tiles scrolling into
                                // view animated from stale
                                // positions over their neighbours.
                                // Placement animation now exists
                                // only mid-drag, when neighbours
                                // must glide once per reorder.
                                if (suggested.isNotEmpty()) item(key = "__suggested") {
                                    Box(Modifier.animateItem(
                                        fadeInSpec = null,
                                        fadeOutSpec = null,
                                        placementSpec = if (dragCat != null) tween(200, easing = FastOutSlowInEasing) else null)
                                        .libraryTileJiggle(libraryEdit, 0)) {
                                        CategoryTile("Suggested", suggested,
                                            onOpen = {
                                                if (!libraryEdit)
                                                    openCategory = "Suggested" },
                                            onLongPress = onLongPress,
                                            onIconDrop = onIconDrop,
                                            onDragStart = onLibraryDragStart,
                                            onDragMove = onLibraryDragMove,
                                            highlight = true)
                                        // Pinned in edit: no drag,
                                        // no remove, taps blocked.
                                        if (libraryEdit) Box(
                                            Modifier.matchParentSize()
                                                .a11yClear()
                                                .pointerInput(Unit) {
                                                    detectTapGestures { } })
                                    }
                                }
                                items(displayCats, key = { it },
                                    contentType = { "category" }) { c ->
                                    val custom = prefs.customCategories
                                        .firstOrNull { it.name == c }
                                    val isDragging = dragCat == c
                                    val catIndex = displayCats.indexOf(c)
                                    val edgeScrollPx = with(
                                        LocalDensity.current) {
                                        70.dp.toPx() }
                                    Box(Modifier
                                        .animateItem(
                                            fadeInSpec = null,
                                            fadeOutSpec = null,
                                            placementSpec = if (dragCat != null) tween(200, easing = FastOutSlowInEasing) else null)
                                        .zIndex(if (isDragging) 2f else 0f)
                                        .onGloballyPositioned {
                                            tileBounds[c] =
                                                it.boundsInRoot() }
                                        .libraryTileJiggle(
                                            libraryEdit && !isDragging,
                                            catIndex + 1)) {
                                        if (isDragging) {
                                            // Single empty landing
                                            // slot; the ghost below
                                            // is the only tile copy.
                                            CategoryDragPlaceholder()
                                        } else {
                                            CategoryTile(c,
                                                grouped[c] ?: emptyList(),
                                                onOpen = {
                                                    if (!libraryEdit)
                                                        openCategory = c },
                                                onLongPress = onLongPress,
                                                onIconDrop = onIconDrop,
                                                onDragStart = onLibraryDragStart,
                                                onDragMove = onLibraryDragMove,
                                                custom = custom,
                                                a11yEnabled =
                                                    !libraryEdit)
                                        }
                                        if (libraryEdit) {
                                            // Whole-tile edit surface,
                                            // composed over tile AND
                                            // placeholder alike (v65:
                                            // unmounting it at pickup
                                            // cancelled the drag —
                                            // see LibraryEdit.kt).
                                            // Tap edits (custom) /
                                            // explains (built-in);
                                            // stationary press picks
                                            // up and drags; a swipe
                                            // scrolls the grid.
                                            Box(Modifier.matchParentSize()
                                                // v136: edit tile
                                                // as labelled
                                                // button; Move
                                                // earlier/later
                                                // persist through
                                                // the same order
                                                // the drag drop
                                                // writes.
                                                .a11yButton(
                                                    label = custom?.name
                                                        ?: tr(c),
                                                    stateDescription =
                                                        a11yJoinDescription(
                                                            listOf(
                                                                tr("Editing"),
                                                                a11yPositionDescription(
                                                                    catIndex,
                                                                    displayCats.size,
                                                                    tr("of")))),
                                                    onClickLabel =
                                                        if (custom != null)
                                                            tr("Edit category")
                                                            else tr("Category"),
                                                    customActions =
                                                        buildList {
                                                            a11yMoveActions(
                                                                catIndex,
                                                                displayCats.size)
                                                                .forEach { move ->
                                                                    add(tr(
                                                                        if (move == A11yMove.Earlier)
                                                                            "Move earlier"
                                                                            else "Move later")
                                                                        to {
                                                                        val newOrder =
                                                                            a11yMovedList(
                                                                                displayCats,
                                                                                catIndex,
                                                                                if (move == A11yMove.Earlier)
                                                                                    -1 else 1)
                                                                        editOrder =
                                                                            newOrder
                                                                        prefs.updateCategoryOrder(
                                                                            newOrder)
                                                                        if (prefs.categoryOrderSort !=
                                                                                "manual")
                                                                            prefs.updateCategoryOrderSort(
                                                                                "manual")
                                                                        Haptics.toggle()
                                                                        Unit })
                                                                }
                                                            if (custom != null) {
                                                                add(tr("Edit category") to {
                                                                    editingCat =
                                                                        custom
                                                                    Unit })
                                                                add(tr("Delete category") to {
                                                                    deletingCat =
                                                                        custom
                                                                    Unit })
                                                            }
                                                        },
                                                    onClick = {
                                                    if (custom != null)
                                                        editingCat = custom
                                                    else Toast.makeText(
                                                        libCtx,
                                                        tr("Built-in categories can't be deleted."),
                                                        Toast.LENGTH_SHORT)
                                                        .show() }))
                                            // Minus badge: custom
                                            // categories only, same
                                            // badge as page edit.
                                            if (custom != null) Box(
                                                Modifier.align(
                                                    Alignment.TopStart)
                                                    .offset(x = (-4).dp,
                                                        y = (-4).dp)
                                                    .size(30.dp)
                                                    .clickable {
                                                        deletingCat = custom }
                                                    .a11yMergedButton(
                                                        tr("Delete category") +
                                                            " " +
                                                            custom.name) {
                                                        deletingCat =
                                                            custom },
                                                contentAlignment =
                                                    Alignment.Center) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = LocalDuoTheme
                                                        .current.sheetSolid,
                                                    shadowElevation = 4.dp,
                                                    modifier = Modifier
                                                        .size(23.dp)
                                                        .border(1.dp,
                                                            LocalDuoTheme
                                                                .current.border,
                                                            CircleShape)) {
                                                    Box(contentAlignment =
                                                        Alignment.Center) {
                                                        DuoGlyph("minus",
                                                            LocalDuoTheme
                                                                .current.onSheet,
                                                            13.dp)
                                                    }
                                                }
                                            }
                                        } else {
                                            // Outside edit the
                                            // name/mini-cluster
                                            // tap opens the
                                            // category; no drag
                                            // (v64: reorder lives
                                            // in Library edit).
                                            BoxWithConstraints(
                                                Modifier.matchParentSize()) {
                                                val tileSide = maxWidth
                                                Box(Modifier.offset(
                                                        x = tileSide / 2,
                                                        y = tileSide / 2)
                                                    .size(tileSide / 2)
                                                    .a11yClear()
                                                    .pointerInput(c, "mini") {
                                                        detectTapGestures(
                                                            onTap = {
                                                                openCategory = c })
                                                    })
                                                Box(Modifier.offset(
                                                        y = tileSide)
                                                    .fillMaxWidth()
                                                    .height((maxHeight -
                                                        tileSide)
                                                        .coerceAtLeast(24.dp))
                                                    .a11yClear()
                                                    .pointerInput(c, "name") {
                                                        detectTapGestures(
                                                            onTap = {
                                                                openCategory = c })
                                                    })
                                            }
                                        }
                                    }
                                }
                                if (libraryEdit) item(key = "__addcat") {
                                    Box(Modifier.animateItem(
                                        fadeInSpec = null,
                                        fadeOutSpec = null,
                                        placementSpec = if (dragCat != null) tween(200, easing = FastOutSlowInEasing) else null)
                                        .libraryTileJiggle(true, 5)) {
                                        AddCategoryTile {
                                            creatingCat = true }
                                    }
                                }
                                // v23: Hidden apps category at the
                                // VERY END — blank placeholder icons
                                // imitating the hidden count, no real
                                // icons/names until the vault unlocks.
                                if (hiddenCount > 0) item(key = "__hidden") {
                                    Box(Modifier.animateItem(
                                        fadeInSpec = null,
                                        fadeOutSpec = null,
                                        placementSpec = if (dragCat != null) tween(200, easing = FastOutSlowInEasing) else null)
                                        .libraryTileJiggle(libraryEdit, 3)) {
                                        Box(if (libraryEdit)
                                                Modifier.a11yClear()
                                                else Modifier) {
                                        HiddenCategoryTile(hiddenCount) {
                                            if (!libraryEdit) {
                                                Haptics.pickup()
                                                onHiddenApps()
                                            }
                                        } }
                                        if (libraryEdit) Box(
                                            Modifier.matchParentSize()
                                                .a11yClear()
                                                .pointerInput(Unit) {
                                                    detectTapGestures { } })
                                    }
                                }
                            }
                            // Drag ghost: the ONE copy of the
                            // tile, tracking the finger in root
                            // coordinates over the grid.
                            val dragging = dragCat
                            val cb = containerBounds
                            if (dragging != null && cb != null &&
                                ghostSizePx.width > 0) {
                                val density = LocalDensity.current
                                Box(Modifier
                                    .offset {
                                        androidx.compose.ui.unit.IntOffset(
                                            (ghostTopLeft.x - cb.left)
                                                .toInt(),
                                            (ghostTopLeft.y - cb.top)
                                                .toInt())
                                    }
                                    .width(with(density) {
                                        ghostSizePx.width.toDp() })
                                    .zIndex(5f)
                                    .a11yClear()
                                    .graphicsLayer {
                                        // v67: same size as the
                                        // tile, lifted shadow; the
                                        // tile itself is opaque via
                                        // CategoryTile(lifted) —
                                        // v66 only set layer alpha,
                                        // but tileBg is translucent
                                        // by design, so neighbours
                                        // still showed through.
                                        alpha = 1f
                                        shadowElevation = 36f
                                        shape = RoundedCornerShape(26.dp)
                                    }) {
                                    CategoryTile(dragging,
                                        grouped[dragging] ?: emptyList(),
                                        onOpen = {},
                                        onLongPress = {},
                                        custom = prefs.customCategories
                                            .firstOrNull {
                                                it.name == dragging },
                                        lifted = true)
                                }
                            }
                            }
                            }
                            if (creatingCat) CustomCategoryEditorDialog(
                                prefs = prefs, existing = null,
                                onDismiss = { creatingCat = false },
                                onSaved = { creatingCat = false })
                            editingCat?.let { custom ->
                                CustomCategoryEditorDialog(
                                    prefs = prefs, existing = custom,
                                    onDismiss = { editingCat = null },
                                    onSaved = { editingCat = null })
                            }
                            deletingCat?.let { custom ->
                                DeleteCategoryDialog(custom,
                                    onDismiss = { deletingCat = null },
                                    onConfirm = {
                                        prefs.deleteCustomCategory(
                                            custom.name)
                                        deletingCat = null
                                        Haptics.toggle()
                                    })
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable
fun DuoChip(label: String, selected: Boolean, darkBg: Boolean = true,
            tint: Color? = null, ai: Boolean = false, onClick: () -> Unit) {
    // v48 (Barney): v46 button colours back — per-label
    // tinted chips and the AI/accent gradient — applied
    // UNIFORMLY throughout every colour scheme. v47 had
    // flattened them to theme chip colours; the uniformity
    // he meant was across schemes (Darker vs normal dark
    // must not change a button's hue), not one flat colour
    // for every button. No theme branch below: same tint,
    // alpha, border and white text in every scheme.
    val theme = LocalDuoTheme.current
    val baseTint = tint ?: bookTint(label)
    Surface(shape = RoundedCornerShape(50),
        color = Color.Transparent,
        shadowElevation = 3.dp,
        modifier = Modifier
            .background(
                if (ai) accentGradient(theme)
                else Brush.linearGradient(listOf(
                    baseTint.copy(alpha = if (selected) 1f else .42f),
                    baseTint.copy(alpha = if (selected) .88f else .30f))),
                RoundedCornerShape(50))
            .border(1.5.dp,
                if (ai) Color.White.copy(alpha = .35f)
                else baseTint.copy(alpha = if (selected) .95f else .85f),
                RoundedCornerShape(50))
            .clickable { onClick() }
            // v136: one merged stop; selected state is
            // announced, not just the check glyph/colour.
            .a11yMergedButton(tr(label),
                selected = if (selected) true else null) {
                onClick() }) {
        // v36 (Barney): chip label exactly centred in its frame
        // (Sort sat off-centre) — no font padding, line height
        // pinned to the font size, content centred both ways.
        Box(contentAlignment = Alignment.Center) {
            // v70: long chip labels (fr "Autoriser la
            // recherche de contacts") shrink instead of
            // pushing the row off-screen.
            val shownChip = if (selected) "✓ " + tr(label)
                else tr(label)
            Text(shownChip,
                fontSize = when {
                    shownChip.length > 26 -> 11.sp
                    shownChip.length > 19 -> 12.sp
                    else -> 14.sp },
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                textAlign = TextAlign.Center, maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(lineHeight = 14.sp,
                    platformStyle = PlatformTextStyle(
                        includeFontPadding = false)),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
        }
    }
}

/** Google "G": the ORIGINAL Google app icon when present (Barnabas:
 *  the hand-drawn arcs looked wrong), drawn arcs only as fallback with
 *  corrected segment angles. */
@Composable
fun GoogleG(size: Dp) {
    val context = LocalContext.current
    val googleIcon = remember {
        try {
            val d = context.packageManager
                .getApplicationIcon("com.google.android.googlequicksearchbox")
            drawableToBitmap(d)?.asImageBitmap()
        } catch (e: Exception) { null }
    }
    if (googleIcon != null) {
        Image(googleIcon, "Google", Modifier.size(size).clip(CircleShape))
        return
    }
    Canvas(Modifier.size(size)) {
        val strokeW = this.size.width * 0.20f
        val inset = strokeW / 2
        val arcSize = Size(this.size.width - strokeW, this.size.height - strokeW)
        fun arc(color: Color, start: Float, sweep: Float) = drawArc(
            color, start, sweep, useCenter = false,
            topLeft = Offset(inset, inset), size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt))
        // 0deg = east, clockwise: blue right, green bottom, yellow
        // left, red top — the real G segment layout.
        arc(Color(0xFF4285F4), -48f, 96f)
        arc(Color(0xFF34A853), 48f, 92f)
        arc(Color(0xFFFBBC05), 140f, 80f)
        arc(Color(0xFFEA4335), 220f, 92f)
        drawRect(Color(0xFF4285F4),
            topLeft = Offset(this.size.width * 0.50f, this.size.height * 0.43f),
            size = Size(this.size.width * 0.48f, strokeW * 0.92f))
    }
}

/**
 * v15 voice search fallback intent, correctly formed. v14 sent
 * RECOGNIZE_SPEECH with LANGUAGE_MODEL="web_search" (not a valid model
 * value) and a guessed Google action — both silently failed, which is
 * why voice did nothing while Lens worked. The primary route is now
 * in-app SpeechRecognizer in SearchOverlay (RECORD_AUDIO permission,
 * listening state, result fills + submits the Google query); this is
 * only the fallback when no recognition service is available.
 */
fun openVoiceSearch(context: Context) {
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now")
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try { context.startActivity(intent); return } catch (e: Exception) { }
    Toast.makeText(context, tr("Voice search isn't available on this device"),
        Toast.LENGTH_SHORT).show()
}

fun openLens(context: Context) {
    val candidates = listOf(
        context.packageManager.getLaunchIntentForPackage("com.google.ar.lens"),
        Intent(Intent.ACTION_VIEW, Uri.parse("https://lens.google.com/")))
    for (i in candidates) {
        if (i == null) continue
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { context.startActivity(i); return } catch (e: Exception) { }
    }
}

/** Set by SearchActivity (Good Lock shortcut) to open device search. */
object SearchLaunchRequest {
    var pending by mutableStateOf(false)
}
object SettingsLaunchRequest {
    var pendingSection by mutableStateOf<String?>(null)
}
/** v14: home gesture / HOME intent while already in the launcher.
 *  Counter bumped from onNewIntent; LauncherRoot + HomeScreen close
 *  settings, search, menus, edit mode and return to the home page. */
object HomeResetRequest {
    var counter by mutableIntStateOf(0)
    /** v57 ROOT CAUSE (Barney: back gesture from hidden apps
     *  went straight home, not to the App Library):
     *  HomeScreen unmounts while the vault is open, so on
     *  return its LaunchedEffect(counter) re-fired with the
     *  STALE counter from an earlier home press and
     *  goToUserPage(0) overrode the Library return. Track
     *  the last counter HomeScreen actually handled: a
     *  remount with the same counter is not a new home
     *  press; a home press while the vault was open still
     *  increments past it and resets properly. */
    var handledCounter: Int = 0
}
/** v29 (Barney): home/back scrolls Discover to the top; any
 *  move off the App Library resets it to its start (category
 *  list, top), never leaving an opened category behind. */
object DiscoverReset {
    var tick by mutableIntStateOf(0)
    /** v36 (Barney): feed scrolled away from the top — shows
     *  the up-arrow; back scrolls to top instead of home. */
    var scrolled by mutableStateOf(false)
    /** v36: bump to scroll the Discover feed to the top. */
    var topTick by mutableIntStateOf(0)
}
/** v191 (audit H10): true only while the Discover page
 *  is the settled, on-screen page (set by HomeScreen).
 *  Discover feeds and WebViews fetch/load only while
 *  this is true (or on an explicit pull-to-refresh) —
 *  never merely because the pager composed them. */
object DiscoverVisibility {
    var visible by mutableStateOf(false)
}
object LibraryReset { var tick by mutableIntStateOf(0) }
/** v55: back from hidden apps returns to App Library first. */
object LibraryReturnRequest {
    var pending by mutableStateOf(false)
}
object LibraryUiState {
    var openCategory by mutableStateOf<String?>(null)
    /** v64: Library edit mode (mirrors page edit). Hoisted
     *  so HomePages can hide the fused search pill while
     *  editing, exactly as page edit hides its neighbours. */
    var editing by mutableStateOf(false)
}
/** v23: suggestion recalculation tick. Bumped on every launcher
 *  trigger (resume/unlock, HOME intent) so dock smart fill, App
 *  Library Suggested and Boo(k) Search suggestions all re-rank
 *  from current habits instead of whenever they first composed. */
object SuggestionRefresh {
    var tick by mutableIntStateOf(0)
}

/** v12 island test: synthetic island event so tap/long-press can be tried. */
fun fireIslandTest(context: Context) {
    // Tapping the extended test island opens Boo(k)'s island settings
    // — visible proof the tap worked (v13 reopened the home screen we
    // were already on, which looked exactly like "tap does nothing").
    val intent = Intent(context, MainActivity::class.java)
        .putExtra("open_island_settings", true)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    val pending = PendingIntent.getActivity(context, 4242, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    IslandState.postTest(context.packageName, pending)
}

@Composable
fun SearchOverlay(apps: List<AppEntry>, recents: List<AppEntry>, dock: List<AppEntry>, mode: SearchMode,
                  originDockPosition: String = "bottom", originSideDock: Boolean = false,
                  onModeChange: (SearchMode) -> Unit, onDismiss: () -> Unit,
                  onLongPressApp: (AppEntry) -> Unit) {
    // v55 icon scope: search/suggestions are non-home surfaces.
    CompositionLocalProvider(LocalIconSurface provides "search") {
        SearchOverlayInner(apps, recents, dock, mode,
            originDockPosition, originSideDock, onModeChange,
            onDismiss, onLongPressApp)
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SearchOverlayInner(apps: List<AppEntry>, recents: List<AppEntry>, dock: List<AppEntry>, mode: SearchMode,
                  originDockPosition: String = "bottom", originSideDock: Boolean = false,
                  onModeChange: (SearchMode) -> Unit, onDismiss: () -> Unit,
                  onLongPressApp: (AppEntry) -> Unit) {
    // v14: system-wide search uses the SAME expanding-bar design as the
    // App Library search Barnabas praised — a bottom-anchored fused pill
    // that morphs open from the search button corner, with the content
    // (suggested / categories / results) floating above the bar and
    // fading behind it. Keyboard-aware: the bar sits directly above the
    // keyboard and the content shrinks to fit (v13 sheet overflowed the
    // top of the screen with the keyboard open — screenshot).
    var query by remember(mode) { mutableStateOf("") }
    val q = query.trim().lowercase()
    val context = LocalContext.current
    val provider = searchProviderOf(
        PrefsStore.get(context).searchProvider)
    val theme = LocalDuoTheme.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(mode) { delay(240); try { focusRequester.requestFocus() } catch (e: Exception) { } }
    BackHandler { onDismiss() }
    LaunchedEffect(query) {
        if (query.trim().length >= 3) {
            delay(900)
            learnFromSearchQuery(PrefsStore.get(context), query)
        }
    }
    // v219 (T1, F3): returns whether an activity
    // actually STARTED. v218's ExecuteSearch branch
    // set occurred = true unconditionally while
    // this swallowed every candidate's failure —
    // the §7 count/fold could record an execution
    // that visibly never happened. Other callers
    // ignore the result, as before.
    fun submitGoogle(rawText: String = query): Boolean {
        val text = rawText.trim(); if (text.isEmpty()) return false
        learnFromSearchQuery(PrefsStore.get(context), text)
        RecentSearches.save(context, text)
        onDismiss()
        val candidates = if (provider.id == "google") listOf(
            Intent(Intent.ACTION_WEB_SEARCH).putExtra("query", text),
            Intent(Intent.ACTION_VIEW, Uri.parse(providerSearchUrl(provider, text)))
        ) else listOf(
            Intent(Intent.ACTION_VIEW,
                Uri.parse(providerSearchUrl(provider, text))))
        for (i in candidates) {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { context.startActivity(i); return true } catch (e: Exception) { }
        }
        return false
    }
    // v15 in-app voice search (see openVoiceSearch for the v14 failure).
    var listening by remember { mutableStateOf(false) }
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    DisposableEffect(Unit) { onDispose {
        try { recognizer?.destroy() } catch (e: Exception) { } } }
    fun startVoice() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            openVoiceSearch(context); return
        }
        try {
            val sr = recognizer ?: SpeechRecognizer.createSpeechRecognizer(context)
                .also { recognizer = it }
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: android.os.Bundle?) {
                    listening = true }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { listening = false }
                override fun onError(error: Int) {
                    listening = false
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            "Didn't catch that — tap the microphone and try again."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            "Microphone permission is needed for voice search."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Voice search needs a connection right now."
                        else -> tr("Voice search failed") + " ($error) — " + tr("try again.")
                    }
                    Toast.makeText(context, tr(msg), Toast.LENGTH_LONG).show()
                }
                override fun onResults(results: android.os.Bundle?) {
                    listening = false
                    val text = results?.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!text.isNullOrBlank()) {
                        query = text
                        submitGoogle(text)
                    }
                }
                override fun onPartialResults(partialResults: android.os.Bundle?) {
                    partialResults?.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                        ?.let { query = it }
                }
                override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
            })
            listening = true
            sr.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            })
        } catch (e: Exception) {
            listening = false
            Log.w("Boo(k)", "voice search start failed", e)
            openVoiceSearch(context)
        }
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoice()
        else Toast.makeText(context,
            tr("Microphone permission is needed for voice search."),
            Toast.LENGTH_LONG).show()
    }
    fun onMicTap() {
        if (listening) {
            try { recognizer?.stopListening() } catch (e: Exception) { }
            listening = false
            return
        }
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED) startVoice()
        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
    val density = LocalDensity.current
    val imeBottomDp = with(density) { WindowInsets.ime.getBottom(density).toDp() }
    // Fused-pill morph in from the search-button corner.
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val morph by animateFloatAsState(if (entered) 1f else 0f, tween(340),
        label = "searchMorph")
    // v19 predictive: web suggestions as you type (debounced) +
    // recent searches, in both modes.
    var webSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(q, mode) {
        // Device search stays on-device: web suggestions only in
        // Google mode.
        if (mode != SearchMode.Google || q.length < 2) {
            webSuggestions = emptyList(); return@LaunchedEffect }
        delay(250)
        webSuggestions = withContext(Dispatchers.IO) { fetchProviderSuggestions(provider, q) }
    }
    var recentSearches by remember { mutableStateOf(RecentSearches.load(context)) }
    // v26 Boo(k) Search everywhere: contacts + files (predictive,
    // debounced, off-main). Missing permission shows an inline
    // prompt row instead of silently returning nothing.
    var contactHits by remember { mutableStateOf<List<ContactHit>>(emptyList()) }
    var fileHits by remember { mutableStateOf<List<FileHit>>(emptyList()) }
    var searchPermTick by remember { mutableIntStateOf(0) }
    val searchPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()) {
        searchPermTick++ }
    LaunchedEffect(q, searchPermTick) {
        if (q.length < 2) { contactHits = emptyList(); fileHits = emptyList()
            return@LaunchedEffect }
        delay(200)
        contactHits = withContext(Dispatchers.IO) { searchContacts(context, q) }
        fileHits = withContext(Dispatchers.IO) { searchFiles(context, q) }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .45f * morph))
        .clickable { onDismiss() }) {
        // v14 bounds fix (cover screenshots): with adjustResize the
        // WINDOW already shrinks for the keyboard while WindowInsets.ime
        // still reports its height — adding ime padding on top double-
        // counted it and pushed the sheet's top frame off-screen.
        // Detect the resized window and only pad for the IME when the
        // window did not shrink; hard-cap the whole column inside the
        // screen (status bar included) so the frame always stays visible
        // and the content scrolls/shrinks instead.
        val screenHeightDp = androidx.compose.ui.platform.LocalConfiguration
            .current.screenHeightDp.dp
        val statusTopDp = with(density) {
            WindowInsets.statusBars.getTop(density).toDp() }
        // v47: pad only for the part of the IME the window
        // did not shrink for (Pixel partial shrink).
        // v72 (Dávid, slab): measure the shrink against
        // this container's own no-IME height, same fix
        // as v62 Library search — the screenHeight proxy
        // misreports on slab Samsung keyboards. Fallback
        // to the proxy if the overlay opened with the
        // keyboard already up (no baseline captured).
        val imeTargetDp = with(density) {
            WindowInsets.imeAnimationTarget.getBottom(density).toDp() }
        val imeDp = maxOf(imeBottomDp, imeTargetDp)
        var baselineHeightDp by remember {
            mutableFloatStateOf(0f) }
        if (imeDp.value <= 0f) baselineHeightDp = maxHeight.value
        val measuredShrinkDp = if (baselineHeightDp > 0f)
            (baselineHeightDp - maxHeight.value).coerceAtLeast(0f)
            else (screenHeightDp - maxHeight).value
                .coerceAtLeast(0f)
        val effectiveImeDp = (imeDp.value - measuredShrinkDp)
            .coerceAtLeast(0f)
        val navBottomDp = with(density) {
            WindowInsets.navigationBars.getBottom(density).toDp() }
        // v72: reserve the REAL fixed chrome (see
        // searchOverlayContentMaxDp) — the old flat
        // 188dp undercounted the 48dp mode row + nav
        // bar and the column cap squashed the search
        // bar itself on slab phones.
        val contentMaxDp = searchOverlayContentMaxDp(
            maxHeight.value, effectiveImeDp,
            statusTopDp.value, navBottomDp.value).dp
        val searchWidthDp = maxWidth
        // v47 (Barney): search bars FULL LENGTH on every
        // surface. The 680dp portrait cap left the Pixel
        // inner bar starting well in from the left while
        // its content card ran full width (screenshot 9096).
        Column(Modifier.align(Alignment.BottomCenter)
            .fillMaxWidth()
            .heightIn(max = (maxHeight - statusTopDp - 8.dp).coerceAtLeast(160.dp))
            .padding(horizontal = 14.dp)
            // v72: IME inset already spans the nav-bar
            // area — clear the taller of the two, never
            // both (double-count gap + squeeze).
            .padding(bottom = searchOverlayBottomPadDp(
                effectiveImeDp, navBottomDp.value).dp)
            .clickable(enabled = false) { }) {
            // ---- Content above the bar, fading behind it ----
            // v72: weight(fill = false) — the panel is the
            // flexible child. Chips and search bar are
            // measured first at full height; the panel
            // scroll area takes what remains, so the bar
            // can never be squashed by a reserve
            // misestimate again.
            Surface(shape = RoundedCornerShape(28.dp), color = theme.sheetSolid, // v219 (T3-1b): opaque — theme.sheet is translucent in every scheme and the home/previous app bled through (the v175 capsule lesson); sheetSolid is the opaque sibling
                shadowElevation = 16.dp,
                modifier = Modifier.weight(1f, fill = false)
                    .fillMaxWidth()
                    .alpha(morph)
                    .offset(y = ((1f - morph) * 36).dp)
                    .border(1.5.dp, accentGradient(theme, .55f),
                        RoundedCornerShape(28.dp))) {
                // v72 audit: provider mode panel content
                // was not scrollable at all — on a short
                // slab screen with the keyboard up it
                // could overflow the panel weight and
                // squeeze the bar the same way. Device
                // mode scrolls its inner column; provider
                // mode scrolls here. (Scroll modifier is
                // remembered unconditionally, applied
                // only in provider mode to avoid nested
                // same-direction scrolling in device mode.)
                val providerPanelScroll = Modifier
                    .heightIn(max = contentMaxDp + 24.dp)
                    .verticalScrollWithEdgeFade()
                Column(Modifier.background(bookGradient(theme))
                    .then(if (mode == SearchMode.Google)
                        providerPanelScroll else Modifier)
                    .padding(horizontal = 16.dp, vertical = 12.dp)) {
                    if (mode == SearchMode.Google) {
                        if (query.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp)).clickable { submitGoogle() }
                                .padding(14.dp)) {
                            DuoGlyph("search", theme.onSheet.copy(alpha = .7f), 20.dp)
                            Spacer(Modifier.width(14.dp))
                            Text(tr("Search") + " ${provider.name} " + tr("for") + " \u201c${query.trim()}\u201d",
                                color = theme.onSheet, fontSize = 16.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f))
                            DuoGlyph("chevron", theme.onSheet.copy(alpha = .45f), 18.dp)
                        }
                        // v19 web predictions as you type.
                        webSuggestions.filter {
                            !it.equals(query.trim(), ignoreCase = true) }
                            .take(5).forEach { suggestion ->
                            Row(verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { submitGoogle(suggestion) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)) {
                                DuoGlyph("search", bookTint(suggestion), 18.dp)
                                Spacer(Modifier.width(14.dp))
                                Text(suggestion, color = theme.onSheet,
                                    fontSize = 15.sp, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (query.isBlank() && recentSearches.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(tr("Recent"), color = theme.onSheet.copy(alpha = .75f),
                                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    RecentSearches.clear(context)
                                    recentSearches = emptyList() }) {
                                    Text(tr("Clear"), color = theme.link, fontSize = 12.sp) }
                            }
                            Row(Modifier.horizontalScrollWithEdgeFade()
                                .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                recentSearches.forEach { r ->
                                    DuoChip(r, false, ai = true) { submitGoogle(r) } }
                            }
                        }
                        // v216 (Intent Search): the
                        // multi-engine fan-out section.
                        // Provider mode only — device mode
                        // never fans out, so on-device
                        // search stays zero-fetch.
                        IntentSearchSection(
                            prefs = PrefsStore.get(context),
                            query = query,
                            onOpenUrl = { url ->
                                onDismiss()
                                try { context.startActivity(
                                    Intent(Intent.ACTION_VIEW,
                                        Uri.parse(url))
                                        .addFlags(
                                            Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                catch (e: Exception) { }
                            })
                        Text(if (query.isBlank())
                            if (listening) tr("Listening… speak now, tap the microphone again to stop.") else tr("Type to search, tap the microphone to speak, or Lens to search with your camera.")
                            else tr("Opens in the Google app / browser."),
                            color = theme.onSheet.copy(alpha = .55f),
                            fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp))
                    } else {
                        var categoryFilter by remember { mutableStateOf<String?>(null) }
                        val searchUsage = remember(apps,
                            SuggestionRefresh.tick) {
                            IntentStore.searchBoosts(context, apps) }
                        // v217 (S1): the describe-it
                        // full app-set scan, computed
                        // ONCE per (apps, query, boosts)
                        // state and shared by both of
                        // its consumers — the ranked
                        // list (via describedScores)
                        // and Best matches (take 4) —
                        // where v216 ran the scan twice
                        // per keystroke (once inside
                        // searchApps, once for Best
                        // matches). Only exists at
                        // q >= 3, exactly the range the
                        // Best-matches pass exists in;
                        // below it, searchApps keeps
                        // its own internal scan, as
                        // before.
                        val describeFull = remember(apps, q,
                            searchUsage,
                            SuggestionRefresh.tick) {
                            if (q.length < 3) emptyList()
                            else describeSearchApps(
                                apps, query,
                                DescribeLearning.load(
                                    context),
                                intentBoosts =
                                    searchUsage,
                                suppressed = IntentStore
                                    .suppressedPackages(
                                        context)) }
                        val ranked = remember(apps, q, categoryFilter,
                            searchUsage, describeFull) {
                            searchApps(apps, query, categoryFilter,
                                usage = searchUsage,
                                describedScores =
                                    if (q.length < 3) null
                                    else describeFull
                                        .associate {
                                            it.app.packageName to
                                                it.score })
                        }
                        // v17: same habit ranking as smart dock fill +
                        // Library Suggested (usage + launches + time of
                        // day), computed off the main thread.
                        val searchContext = LocalContext.current
                        var suggested by remember(apps) {
                            mutableStateOf((recents + dock).distinctBy { appKey(it) }.take(12)) }
                        LaunchedEffect(apps, SuggestionRefresh.tick) {
                            val ranked = withContext(Dispatchers.IO) {
                                smartDockFill(searchContext, apps, emptyList(), 12) }
                            if (ranked.isNotEmpty()) {
                                val suppressed = IntentStore
                                    .suppressedPackages(searchContext)
                                suggested = (ranked + recents + dock)
                                    .filter { it.packageName !in
                                        suppressed ||
                                        ranked.any { r ->
                                            r.packageName ==
                                                it.packageName } }
                                    .distinctBy { appKey(it) }
                                    .take(12)
                            }
                        }
                        // v146 describe-it: shortcuts also
                        // match a described need ("connect
                        // my headphones" -> Bluetooth).
                        val describeIds = remember(q) {
                            describeSettingsIds(query) }
                        // v217 (S1): memoised on the
                        // two states it depends on —
                        // v216 re-ran this filter (with
                        // its Levenshtein calls) inline
                        // on EVERY recomposition.
                        val settingsShortcuts = remember(q,
                            describeIds) {
                        listOf(
                            Triple("Wi-Fi", Settings.ACTION_WIFI_SETTINGS, "wifi"),
                            Triple("Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS, "bluetooth"),
                            Triple("Display", Settings.ACTION_DISPLAY_SETTINGS, "display"),
                            Triple("Battery", Settings.ACTION_BATTERY_SAVER_SETTINGS, "battery"),
                            Triple("Apps", Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS, "settings"),
                            Triple("Notifications", Settings.ACTION_APP_NOTIFICATION_SETTINGS, "settings"),
                            Triple("Wallpaper", Intent.ACTION_SET_WALLPAPER, "display"),
                            Triple("Accessibility", Settings.ACTION_ACCESSIBILITY_SETTINGS, "accessibility"),
                            Triple("Sound", Settings.ACTION_SOUND_SETTINGS, "music"),
                            Triple("Security", Settings.ACTION_SECURITY_SETTINGS, "passwords")
                        ).filter { q.isEmpty() ||
                            predictiveTextMatch(it.first, q) ||
                            it.third in describeIds }
                            .map { it.first to it.second } }
                        // v215 (§8 predictive search):
                        // the shared core's ranked list
                        // for this surface — catalogue
                        // built once per app set, the
                        // core re-run per keystroke.
                        // Typed prefix is used for
                        // matching only, never stored.
                        val prefs = PrefsStore.get(context)
                        val predictiveCatalogue = remember(
                            apps, SuggestionRefresh.tick) {
                            val counts = RecentApps.counts(
                                context, "launchCounts")
                            val pinnedKeys =
                                (prefs.dockKeys
                                    ?: emptyList()).toSet() +
                                    prefs.pinnedApps.map {
                                        it.key }
                            val pinnedPkgs = apps.filter {
                                appKey(it) in pinnedKeys }
                                .map { it.packageName }
                                .toSet()
                            predictiveCandidates(apps,
                                counts, pinnedPkgs) }
                        // v217 (S1): predictions are
                        // computed ASYNCHRONOUSLY,
                        // latest-wins, off the main
                        // thread — where v215/v216 ran
                        // launcherPredict synchronously
                        // inside this composition on
                        // every keystroke (the lag the
                        // trace convicted). The shape
                        // follows the two paths this
                        // codebase already engineered
                        // (web suggestions 250 ms /
                        // contacts 200 ms, both
                        // debounced + off-main): a
                        // shorter 120 ms debounce for
                        // typed queries, because this
                        // list is the primary surface
                        // and must feel attached to the
                        // keys; Dispatchers.Default
                        // rather than IO, because the
                        // work is CPU-bound scoring,
                        // not IO. Zero-query ("Likely
                        // right now") skips the
                        // debounce so the surface opens
                        // populated. LaunchedEffect
                        // restarts per keystroke, so a
                        // superseded pass is cancelled
                        // and its result never lands —
                        // only the latest query's list
                        // is ever assigned.
                        // v219 (T3-1a): predictions
                        // are TAGGED with the query
                        // that produced them; the
                        // branch below follows the
                        // tag, so a heading never
                        // sits over another query's
                        // rows during the debounce +
                        // compute window.
                        // v219 (T1): landings pass
                        // through the press gate —
                        // while a row press is in
                        // progress the new list is
                        // DEFERRED, so the pressed
                        // row can neither be
                        // disposed nor displaced
                        // mid-press (the filmed
                        // dropped concept taps).
                        var predictions by remember {
                            mutableStateOf(
                                TaggedPredictions("",
                                    emptyList())) }
                        val predictionGate = remember {
                            PredictionListGate() }
                        var pendingPredictionTag by
                            remember { mutableStateOf("") }
                        fun applyPredictionLanding(
                                landed: TaggedPredictions) {
                            val applied = predictionGate
                                .offer(landed.items)
                            if (applied != null)
                                predictions =
                                    TaggedPredictions(
                                        landed.query,
                                        applied)
                            else pendingPredictionTag =
                                landed.query
                        }
                        LaunchedEffect(query,
                            predictiveCatalogue,
                            SuggestionRefresh.tick) {
                            if (query.isNotBlank())
                                delay(120)
                            val result = withContext(
                                Dispatchers.Default) {
                                launcherPredict(context,
                                    prefs, query,
                                    predictiveCatalogue) }
                            applyPredictionLanding(
                                TaggedPredictions(
                                    query, result))
                        }
                        val predictiveTracker = remember {
                            PredictiveSessionTracker() }
                        LaunchedEffect(predictions) {
                            predictiveTracker.noteShown(
                                predictions.items.map {
                                    it.candidateId }) }
                        DisposableEffect(Unit) {
                            onDispose {
                                val dismissed =
                                    predictiveTracker
                                        .endSession()
                                LearningStore.addScoreboard(
                                    context,
                                    predictiveTracker
                                        .shownTotal,
                                    predictiveTracker
                                        .acceptedTotal,
                                    dismissed) } }
                        fun onPredictionPick(
                                p: com.walhsys.bookcore
                                    .search.Prediction) {
                            // v218 (S5, dead-taps trace):
                            // the effect is decided
                            // FIRST, by the pure
                            // predictionPickEffect —
                            // and the §7 acceptance
                            // count + the EXPLICIT
                            // fold run BELOW the
                            // branch, only when an
                            // effect actually
                            // occurred. v217 ran both
                            // at handler entry, so a
                            // dead tap (a rewrite to
                            // the string already in
                            // the box) taught the
                            // engine and inflated the
                            // scoreboard with a
                            // choice the user never
                            // perceived.
                            val effect =
                                predictionPickEffect(
                                    p, query)
                            var occurred = false
                            when (effect) {
                                is PredictionPickEffect
                                    .Navigate -> {
                                    when {
                                        p.candidateId.startsWith(
                                            "app:") -> {
                                            val target = apps
                                                .firstOrNull {
                                                    it.packageName ==
                                                        p.candidateId
                                                            .removePrefix(
                                                                "app:") }
                                            if (target != null) {
                                                onDismiss()
                                                launchApp(context,
                                                    target)
                                                occurred = true
                                            } }
                                        p.candidateId.startsWith(
                                            "setting:") -> {
                                            val sid = p.candidateId
                                                .removePrefix(
                                                    "setting:")
                                            val st =
                                                (androidDeepSettings +
                                                    bookDeepSettings())
                                                    .firstOrNull {
                                                        it.id == sid }
                                            if (st != null) {
                                                onDismiss()
                                                if (st.route != null)
                                                    SettingsLaunchRequest
                                                        .pendingSection =
                                                        st.route
                                                else try {
                                                    context.startActivity(
                                                        Intent(
                                                            st.androidAction)
                                                            .addFlags(
                                                                Intent.FLAG_ACTIVITY_NEW_TASK))
                                                } catch (e: Exception) {
                                                    try {
                                                        context.startActivity(
                                                            Intent(Settings.ACTION_SETTINGS)
                                                                .addFlags(
                                                                    Intent.FLAG_ACTIVITY_NEW_TASK))
                                                    } catch (e2: Exception) { }
                                                }
                                                occurred = true
                                            } }
                                    }
                                }
                                is PredictionPickEffect
                                    .ExecuteSearch -> {
                                    // v218 (S5): a concept
                                    // tap EXECUTES the
                                    // search for the
                                    // concept's canonical
                                    // text through the
                                    // existing submit
                                    // path (Barney's
                                    // ruling, 27 Dec —
                                    // the trace's
                                    // recommendation,
                                    // §8's "the thing
                                    // they mean"). It
                                    // fires even when
                                    // the text equals
                                    // the current query:
                                    // that equality was
                                    // the dead tap.
                                    if (effect.text
                                            .isNotBlank()) {
                                        // v219 (T1, F3):
                                        // occurred is
                                        // whether an
                                        // activity
                                        // actually
                                        // started —
                                        // the §7 count
                                        // and fold
                                        // below gate
                                        // on exactly
                                        // this.
                                        occurred =
                                            submitGoogle(
                                                effect.text)
                                    }
                                }
                                is PredictionPickEffect
                                    .RewriteQuery -> {
                                    query = effect.text
                                    occurred = true
                                }
                                PredictionPickEffect
                                    .NoEffect -> {
                                    // A completion equal
                                    // to the query: no
                                    // visible effect
                                    // exists, and none
                                    // is counted.
                                }
                            }
                            // v219 (T1, F2): one
                            // DiagLog line per press
                            // outcome — kind and
                            // effect only, never the
                            // query (§8).
                            DiagLog.log(context,
                                pressOutcomeLine(
                                    predictionKindToken(
                                        p.candidateId),
                                    true,
                                    effect.javaClass
                                        .simpleName,
                                    occurred))
                            if (occurred) {
                                predictiveTracker
                                    .noteAccepted()
                                // §8: only the CHOSEN
                                // result's concept IDs
                                // fold, at EXPLICIT —
                                // the typed text never
                                // does, and (v218) a
                                // no-effect pick is
                                // not a choice.
                                if (prefs.learningConsented &&
                                    prefs.learnFromSearch)
                                    LearningStore
                                        .foldExplicitPick(
                                            context,
                                            p.matchedConceptIds,
                                            IntentStore
                                                .sensitivity(
                                                    context))
                            }
                        }
                        // v219 (T3-1a): the branch
                        // follows the TAGGED list's
                        // query, not the raw in-flight
                        // query — it flips only when
                        // the first emission for the
                        // new query lands.
                        val branchQ =
                            predictiveBranchQuery(
                                predictions)
                        // v219 (T1-D, D1 —
                        // zero-query trace §5/§7):
                        // the zero-query Likely
                        // shelf renders OUTSIDE the
                        // scrollable column below.
                        // The verticalScroll ancestor
                        // was the one element in
                        // these rows' press path
                        // with silent press-cancel
                        // power (exposure convicted,
                        // mechanism not — D2's
                        // arrival lines are the
                        // instrument that closes
                        // it). The scroll region
                        // starts beneath the shelf;
                        // everything below it keeps
                        // its scroll behaviour.
                        if (branchQ.isEmpty() &&
                            categoryFilter == null) {
PredictivePredictionsSection(
                                    "Likely right now",
                                    predictions.items, apps,
                                    ::onPredictionPick,
                                    onPressStart = { ap ->
                                        // v219 (T1-D, D2):
                                        // the ARRIVAL
                                        // line, logged
                                        // when the press
                                        // reaches the
                                        // row — brackets
                                        // the outcome
                                        // line so a
                                        // share separates
                                        // arrival worlds.
                                        DiagLog.log(context,
                                            pressArrivalLine(
                                                predictionKindToken(
                                                    ap.candidateId)))
                                        predictionGate
                                            .beginPress() },
                                    onPressEnd = {
                                        predictionGate
                                            .endPress()
                                            ?.let { deferred ->
                                                predictions =
                                                    TaggedPredictions(
                                                        pendingPredictionTag,
                                                        deferred) } },
                                    onPressCancelled = { cp ->
                                        DiagLog.log(context,
                                            pressOutcomeLine(
                                                predictionKindToken(
                                                    cp.candidateId),
                                                false,
                                                "none",
                                                false)) })
                        }
                        Column(Modifier.heightIn(max = contentMaxDp)
                            .verticalScrollWithEdgeFade(
                                bottomFadeDp = 54f,
                                armEndFadeUntilMeasured = true)) {
                            if (branchQ.isEmpty() && categoryFilter == null) {
                                // Suggested: ONE row by default, chevron
                                // expands to the full grid (tasteful,
                                // easy to revert — Barnabas was unsure).
                                var suggestedExpanded by remember { mutableStateOf(false) }
                                // v19 fix: same column maths as SearchAppGrid (content
                                // width / 92) — /82 took 5 into a 4-wide grid,
                                // leaving a random 2nd row with 1 app.
                                val suggestedCols = ((searchWidthDp.value - 60) / 92).toInt().coerceIn(4, 8)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(tr("For now"), color = theme.onSheet.copy(alpha = .75f),
                                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f))
                                    if (suggested.size > suggestedCols)
                                        Surface(shape = CircleShape, color = theme.chipBg,
                                            modifier = Modifier.size(30.dp).clickable {
                                                suggestedExpanded = !suggestedExpanded }) {
                                            Box(contentAlignment = Alignment.Center) {
                                                DuoGlyph(if (suggestedExpanded) "chevronUp" else "chevronDown",
                                                    theme.onSheet.copy(alpha = .8f), 16.dp)
                                            }
                                        }
                                }
                                if (PrefsStore.get(context)
                                        .intentShowReasons &&
                                    PrefsStore.get(context)
                                        .intentEngineEnabled &&
                                    PrefsStore.get(context)
                                        .intentPausedUntil <=
                                        System.currentTimeMillis() &&
                                    suggested.isNotEmpty()) {
                                    var reason by remember(suggested,
                                        SuggestionRefresh.tick) {
                                        mutableStateOf<String?>(null) }
                                    LaunchedEffect(suggested,
                                        SuggestionRefresh.tick) {
                                        reason = withContext(
                                            Dispatchers.IO) {
                                            IntentStore.rankingFor(
                                                searchContext,
                                                suggested.first(), apps)
                                                ?.let { IntentStore
                                                    .reasonText(it, apps) } }
                                    }
                                    reason?.let {
                                        Text(it,
                                            color = theme.onSheet
                                                .copy(alpha = .58f),
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow =
                                                TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .padding(bottom = 4.dp))
                                    }
                                }
                                if (recentSearches.isNotEmpty()) {
                                    // v57 (Barney): Clear recents in
                                    // global/device search, same
                                    // header + Clear as Google mode.
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(tr("Recent"), color = theme.onSheet.copy(alpha = .75f),
                                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f))
                                        TextButton(onClick = {
                                            RecentSearches.clear(context)
                                            recentSearches = emptyList() }) {
                                            Text(tr("Clear"), color = theme.link, fontSize = 12.sp) }
                                    }
                                    Row(Modifier.horizontalScrollWithEdgeFade()
                                        .padding(bottom = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        recentSearches.forEach { r ->
                                            DuoChip(r, false, ai = true) { query = r } }
                                    }
                                }
                                SearchAppGrid(
                                    if (suggestedExpanded) suggested
                                    else suggested.take(suggestedCols),
                                    onDismiss, onLongPressApp,
                                    columnsOverride = suggestedCols)
                                Spacer(Modifier.height(8.dp))
                                Text(tr("Categories"), color = theme.onSheet.copy(alpha = .75f),
                                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                // v72 (Dávid): bounded chip sets
                                // wrap instead of scrolling
                                // sideways — the horizontal row
                                // clipped Shopping at the panel
                                // edge on slab widths. The panel
                                // already scrolls vertically.
                                FlowRow(Modifier.padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    presentCategoryNames(apps).forEach { cat ->
                                        DuoChip(cat, false) { categoryFilter = cat }
                                    }
                                }
                            } else {
                                // v215 (§8): the core's
                                // ranked predictions for
                                // what he is typing, above
                                // the describe-it matches —
                                // one list, his pick folds
                                // its concept IDs only.
                                PredictivePredictionsSection(
                                    "Predicted for you",
                                    predictions.items, apps,
                                    ::onPredictionPick,
                                    onPressStart = { ap ->
                                        // v219 (T1-D, D2):
                                        // the ARRIVAL
                                        // line, logged
                                        // when the press
                                        // reaches the
                                        // row — brackets
                                        // the outcome
                                        // line so a
                                        // share separates
                                        // arrival worlds.
                                        DiagLog.log(context,
                                            pressArrivalLine(
                                                predictionKindToken(
                                                    ap.candidateId)))
                                        predictionGate
                                            .beginPress() },
                                    onPressEnd = {
                                        predictionGate
                                            .endPress()
                                            ?.let { deferred ->
                                                predictions =
                                                    TaggedPredictions(
                                                        pendingPredictionTag,
                                                        deferred) } },
                                    onPressCancelled = { cp ->
                                        DiagLog.log(context,
                                            pressOutcomeLine(
                                                predictionKindToken(
                                                    cp.candidateId),
                                                false,
                                                "none",
                                                false)) })
                                // v146 describe-it best matches:
                                // explained, tap learns the
                                // choice on-device (concept
                                // only, never the raw query).
                                // v147: Intent ranking +
                                // feedback help here too
                                // (standing rule) — same
                                // boosts as plain search,
                                // Don't-suggest honoured.
                                // v217 (S1): Best matches
                                // are the shared describe
                                // scan's top 4 — the same
                                // single per-keystroke
                                // computation that feeds
                                // the ranked list above
                                // (describeFull), not a
                                // second scan.
                                val describeMatches =
                                    describeFull.take(4)
                                // v147 deep settings: the
                                // actual setting first,
                                // explained ("screen
                                // brighter" -> Brightness),
                                // above app matches.
                                val deepMatches = remember(q) {
                                    if (q.length < 3) emptyList()
                                    else describeDeepSettings(
                                        query).take(3) }
                                if (deepMatches.isNotEmpty() ||
                                    describeMatches.isNotEmpty()) {
                                    Text(tr("Best matches"),
                                        color = theme.onSheet
                                            .copy(alpha = .75f),
                                        fontSize = 13.sp,
                                        fontWeight =
                                            FontWeight.SemiBold)
                                    deepMatches.forEach { dm ->
                                        Row(verticalAlignment =
                                            Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    RecentSearches.save(
                                                        context, query)
                                                    onDismiss()
                                                    val st = dm.setting
                                                    if (st.route != null)
                                                        SettingsLaunchRequest
                                                            .pendingSection =
                                                            st.route
                                                    else try {
                                                        context.startActivity(
                                                            Intent(st.androidAction)
                                                                .addFlags(
                                                                    Intent.FLAG_ACTIVITY_NEW_TASK))
                                                    } catch (e: Exception) {
                                                        try {
                                                            context.startActivity(
                                                                Intent(Settings.ACTION_SETTINGS)
                                                                    .addFlags(
                                                                        Intent.FLAG_ACTIVITY_NEW_TASK))
                                                        } catch (e2: Exception) { }
                                                    }
                                                }.padding(
                                                    horizontal = 10.dp,
                                                    vertical = 8.dp)) {
                                            Box(Modifier.size(38.dp)
                                                .clip(currentIconShape())
                                                .background(theme.onSheet
                                                    .copy(alpha = .14f)),
                                                contentAlignment =
                                                    Alignment.Center) {
                                                DuoGlyph("settings",
                                                    theme.onSheet,
                                                    20.dp) }
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(tr(dm.setting.title),
                                                    color = theme.onSheet,
                                                    fontSize = 15.sp,
                                                    maxLines = 1,
                                                    overflow =
                                                        TextOverflow.Ellipsis)
                                                Text(tr("Matches what you described") +
                                                    " \u00b7 " +
                                                    dm.setting.subtitle,
                                                    color = theme.onSheet
                                                        .copy(alpha = .55f),
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow =
                                                        TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                    describeMatches.forEach { m ->
                                        Row(verticalAlignment =
                                            Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    DescribeLearning
                                                        .record(context,
                                                            m.concept.id,
                                                            m.app.packageName)
                                                    RecentSearches.save(
                                                        context, query)
                                                    onDismiss()
                                                    launchApp(context,
                                                        m.app)
                                                }.padding(
                                                    horizontal = 10.dp,
                                                    vertical = 8.dp)) {
                                            val mIcon =
                                                displayIconOf(m.app)
                                            if (mIcon != null) Image(
                                                mIcon, null,
                                                Modifier.size(38.dp)
                                                    .clip(currentIconShape()))
                                            else Box(Modifier.size(38.dp)
                                                .clip(currentIconShape())
                                                .background(theme.onSheet
                                                    .copy(alpha = .14f)),
                                                contentAlignment =
                                                    Alignment.Center) {
                                                Text(m.app.label.take(1),
                                                    color = theme.onSheet,
                                                    fontWeight =
                                                        FontWeight.Bold) }
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(m.app.label,
                                                    color = theme.onSheet,
                                                    fontSize = 15.sp,
                                                    maxLines = 1,
                                                    overflow =
                                                        TextOverflow.Ellipsis)
                                                Text(tr("Matches what you described") +
                                                    " \u00b7 " +
                                                    tr(m.app.category),
                                                    color = theme.onSheet
                                                        .copy(alpha = .55f),
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow =
                                                        TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(tr(categoryFilter ?: "Apps"), color = theme.onSheet.copy(alpha = .75f),
                                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    if (categoryFilter != null) TextButton(onClick = { categoryFilter = null }) {
                                        Text(tr("Clear"), color = theme.link, fontSize = 13.sp)
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text("${ranked.size} " + tr("found"), color = theme.onSheet.copy(alpha = .5f), fontSize = 12.sp)
                                }
                                // v19 predictions: matching categories +
                                // web completions above the app grid.
                                if (q.isNotEmpty()) {
                                    // v217 (S1): memoised
                                    // on (apps, q) — v216
                                    // computed this inline
                                    // on EVERY
                                    // recomposition, not
                                    // only on keystrokes
                                    // (the trace's row (e)).
                                    val catMatches = remember(
                                        apps, q) {
                                        presentCategoryNames(apps).filter { c ->
                                            predictiveTextMatch(c, q) ||
                                            predictiveTextMatch(tr(c), q) ||
                                            c in describeCategoryMatches(
                                                presentCategoryNames(apps),
                                                query) } }
                                    if (catMatches.isNotEmpty() ||
                                        webSuggestions.isNotEmpty())
                                    FlowRow(Modifier.padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        catMatches.forEach { c ->
                                            DuoChip(c, false) { categoryFilter = c } }
                                        webSuggestions.take(4).forEach { w ->
                                            DuoChip(w, false, ai = true) {
                                                submitGoogle(w) } }
                                    }
                                }
                                if (ranked.isEmpty()) Text(tr("No apps match") + " \u201c${query.trim()}\u201d.",
                                    color = theme.onSheet.copy(alpha = .7f), fontSize = 14.sp,
                                    modifier = Modifier.padding(vertical = 14.dp))
                                else SearchAppGrid(ranked.take(48), { RecentSearches.save(context, query); onDismiss() }, onLongPressApp)
                            }
                            if (q.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text(tr("Contacts"), color = theme.onSheet.copy(alpha = .75f),
                                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                if (!hasContactsPermission(context))
                                    DuoChip("Allow contacts search", false, ai = true) {
                                        searchPermLauncher.launch(arrayOf(
                                            Manifest.permission.READ_CONTACTS)) }
                                else if (contactHits.isEmpty())
                                    Text(tr("No contacts match."), color = theme.onSheet.copy(alpha = .55f),
                                        fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp))
                                contactHits.forEach { hit ->
                                    Row(verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                RecentSearches.save(context, query)
                                                onDismiss()
                                                try { context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, hit.lookupUri)
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                                } catch (e: Exception) { }
                                            }.padding(horizontal = 10.dp, vertical = 9.dp)) {
                                        Box(Modifier.size(38.dp).clip(CircleShape)
                                            .background(bookTint(hit.name).copy(alpha = .30f)),
                                            contentAlignment = Alignment.Center) {
                                            Text(hit.name.take(1).uppercase(),
                                                color = theme.onSheet, fontWeight = FontWeight.Bold) }
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(hit.name, color = theme.onSheet, fontSize = 15.sp,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(tr(hit.detail), color = theme.onSheet.copy(alpha = .55f),
                                                fontSize = 12.sp)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(tr("Files"), color = theme.onSheet.copy(alpha = .75f),
                                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                if (!hasFilesPermission(context))
                                    DuoChip("Allow files search", false, ai = true) {
                                        searchPermLauncher.launch(mediaPermissions()) }
                                else if (fileHits.isEmpty())
                                    Text(tr("No files match."), color = theme.onSheet.copy(alpha = .55f),
                                        fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp))
                                fileHits.forEach { hit ->
                                    Row(verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                RecentSearches.save(context, query)
                                                onDismiss()
                                                try { context.startActivity(
                                                    Intent(Intent.ACTION_VIEW)
                                                        .setDataAndType(hit.uri, hit.mime)
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or
                                                            Intent.FLAG_GRANT_READ_URI_PERMISSION))
                                                } catch (e: Exception) {
                                                    Toast.makeText(context,
                                                        tr("No app can open") + " ${hit.name}",
                                                        Toast.LENGTH_SHORT).show() }
                                            }.padding(horizontal = 10.dp, vertical = 9.dp)) {
                                        DuoGlyph("folder", bookTint(hit.name), 22.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(hit.name, color = theme.onSheet, fontSize = 15.sp,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(tr(hit.detail), color = theme.onSheet.copy(alpha = .55f),
                                                fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                            if (settingsShortcuts.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text(tr("Settings"), color = theme.onSheet.copy(alpha = .75f),
                                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                // v72: wrap, don't clip (see
                                // Categories above) — Battery
                                // was cut at the panel edge.
                                FlowRow(Modifier.padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    settingsShortcuts.forEach { (name, action) ->
                                        DuoChip(name, false) {
                                            onDismiss()
                                            val i = Intent(action); i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            try { context.startActivity(i) } catch (e: Exception) {
                                                try {
                                                    val j = Intent(Settings.ACTION_SETTINGS)
                                                    j.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(j)
                                                } catch (e2: Exception) { }
                                            }
                                        }
                                    }
                                }
                            }
                            // v72: trailing room so the last
                            // row scrolls fully clear of the
                            // panel's bottom edge fade instead
                            // of sitting dimmed inside it.
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            // ---- Mode chips ----
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.alpha(morph)) {
                // v70: chips scroll (long translations +
                // provider name overflowed slab widths);
                // Close stays fixed and reachable.
                Row(horizontalArrangement =
                        Arrangement.spacedBy(8.dp),
                    verticalAlignment =
                        Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                        .horizontalScrollWithEdgeFade()) {
                    // v85 (David): chip order matches
                    // the dock pill — provider first/
                    // top, device search second — so
                    // the panel reads in the same
                    // sequence as the two buttons.
                    DuoChip(provider.name,
                        mode == SearchMode.Google,
                        tint = provider.brand) {
                        onModeChange(SearchMode.Google) }
                    DuoChip("Search device",
                        mode == SearchMode.Device, ai = true) {
                        onModeChange(SearchMode.Device) }
                }
                TextButton(onClick = onDismiss) {
                    Text(tr("Close"), color = theme.onSheet) }
            }
            Spacer(Modifier.height(10.dp))
            // ---- v24 true morph from the search pill, exactly
            // like Library search: starts at the pill footprint
            // (54x104 side / 104x54 bottom) in the pill corner
            // with the originating dot inside, grows into the
            // full bar. The pill itself is hidden while open
            // (searchOverlayOpen), so no buttons sit behind. ----
            Box(Modifier.fillMaxWidth(), contentAlignment =
                if (originSideDock && originDockPosition == "left")
                    Alignment.CenterStart else Alignment.CenterEnd) {
                val pillW = if (originSideDock) 54.dp else 104.dp
                val pillH = if (originSideDock) 104.dp else 54.dp
                val fullW = searchBarWidthDp(searchWidthDp.value).dp
                    .coerceAtLeast(pillW)
                val barW = pillW + (fullW - pillW) * morph
                val barH = pillH + (58.dp - pillH) * morph
                if (mode == SearchMode.Google) {
                    val pillBg = if (provider.id == "google") {
                        if (theme.isLight) Color.White.copy(alpha = .94f)
                        else Color(0xFF202124).copy(alpha = .88f)
                    } else provider.barBg.copy(alpha = .96f)
                    val pillFg = if (provider.id == "google") {
                        if (theme.isLight) Color(0xFF202124)
                        else Color.White
                    } else provider.barFg
                    Surface(shape = RoundedCornerShape(50), color = pillBg,
                        shadowElevation = 10.dp,
                        modifier = Modifier.width(barW).height(barH)
                            .border(1.dp, pillFg.copy(alpha = .18f), RoundedCornerShape(50))) {
                        if (morph < 0.35f) Box(Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center) {
                            SearchDot(provider.mark,
                                if (provider.id == "google")
                                    Color.White.copy(alpha = .92f)
                                else provider.brand,
                                if (provider.id == "google")
                                    Color(0xFF4285F4)
                                else Color.White,
                                description = "") { }
                        } else Row(verticalAlignment = Alignment.CenterVertically,
                            // v72: fill the bar height so the
                            // field/placeholder centre in the
                            // full 58dp, not the row's own
                            // intrinsic height at the top.
                            modifier = Modifier.fillMaxHeight()
                                .padding(start = 16.dp, end = 6.dp)) {
                            if (provider.id == "google")
                                GoogleG(26.dp)
                            else Box(Modifier.size(26.dp)
                                .clip(CircleShape)
                                .background(provider.brand),
                                contentAlignment =
                                    Alignment.Center) {
                                Text(provider.mark,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp) }
                            BasicTextField(value = query, onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(color = pillFg, fontSize = 17.sp),
                                cursorBrush = SolidColor(provider.brand),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { submitGoogle() }),
                                modifier = Modifier.weight(1f).focusRequester(focusRequester)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                decorationBox = { inner ->
                                    Box(contentAlignment =
                                        Alignment.CenterStart) {
                                        if (query.isEmpty()) Text(
                                            if (provider.id == "google")
                                                tr("Search")
                                            else tr("Search") + " ${provider.name}",
                                            color = pillFg.copy(alpha = .72f),
                                            fontSize = 17.sp,
                                            lineHeight = 21.sp,
                                            maxLines = 1)
                                        inner()
                                    }
                                })
                            Box(Modifier.size(48.dp).clip(CircleShape)
                                .background(if (listening) theme.accent
                                    else Color.Transparent)
                                .clickable { onMicTap() }
                                .a11yMergedButton(
                                    tr("Voice search"),
                                    stateDescription = if (listening)
                                        tr("Listening") else null) {
                                    onMicTap() },
                                contentAlignment = Alignment.Center) {
                                DuoGlyph("mic",
                                    if (listening) theme.onAccent else pillFg, 23.dp)
                            }
                            if (provider.id == "google")
                            Box(Modifier.size(48.dp).clip(CircleShape)
                                .clickable { openLens(context) }
                                .a11yMergedButton(
                                    "Google Lens") { // proper noun
                                    openLens(context) },
                                contentAlignment = Alignment.Center) {
                                DuoGlyph("lens", pillFg, 23.dp)
                            }
                        }
                    }
                } else {
                    Surface(shape = RoundedCornerShape(50), color = theme.searchBarBg,
                        shadowElevation = 10.dp,
                        modifier = Modifier.width(barW).height(barH)
                            .border(1.5.dp, accentGradient(theme),
                                RoundedCornerShape(50))
                            .frostedGlass(theme, 50f)) {
                        if (morph < 0.35f) Box(Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center) {
                            SearchDot("\u2315", theme.accent, Color.White,
                                description = "") { }
                        } else Row(verticalAlignment = Alignment.CenterVertically,
                            // v72: full bar height, centred
                            // field (see provider bar above).
                            modifier = Modifier.fillMaxHeight()
                                .padding(start = 18.dp, end = 8.dp)) {
                            DuoGlyph("search", theme.accent, 20.dp)
                            BasicTextField(value = query, onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(color = theme.onSheet, fontSize = 17.sp),
                                cursorBrush = SolidColor(theme.onSheet),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                modifier = Modifier.weight(1f).focusRequester(focusRequester)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                decorationBox = { inner ->
                                    Box(contentAlignment =
                                        Alignment.CenterStart) {
                                        if (query.isEmpty()) Text(tr("Search, or describe what you need…"),
                                            color = theme.onSheet.copy(alpha = .55f), fontSize = 16.sp,
                                            lineHeight = 20.sp, maxLines = 1)
                                        inner()
                                    }
                                })
                            if (query.isNotEmpty()) Box(Modifier.size(48.dp).clip(CircleShape)
                                .clickable { query = "" }
                                .a11yMergedButton(
                                    tr("Clear search")) {
                                    query = "" },
                                contentAlignment = Alignment.Center) {
                                DuoGlyph("close", theme.onSheet.copy(alpha = .7f), 17.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchAppGrid(list: List<AppEntry>, onDismiss: () -> Unit, onLongPressApp: (AppEntry) -> Unit,
                  columnsOverride: Int? = null) {
    val context = LocalContext.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // v71 audit: same fixed-icon/minimum-columns
        // squash on narrow panes (multi-window). Dock is
        // hidden while searching, so full width normally;
        // columns/icon still derive from actual width.
        val searchLayout = appGridLayout(maxWidth.value,
            columnsOverride
                ?: (maxWidth.value / 92).toInt().coerceIn(4, 8))
        val columns = searchLayout.columns
        val searchIconDp = minOf(54f, searchLayout.iconDp)
        Column(Modifier.padding(top = 6.dp)) {
            list.chunked(columns).forEach { rowApps ->
                Row {
                    rowApps.forEach { app ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                                .combinedClickable(
                                    onClick = { onDismiss(); launchApp(context, app) },
                                    onLongClick = {
                                        InteractionGuard.appLongPressAt = System.currentTimeMillis()
                                        onLongPressApp(app)
                                    })
                                .a11yMergedButton(app.label,
                                    onClickLabel = tr("Open") +
                                        " " + app.label,
                                    onLongClickLabel =
                                        tr("App options"),
                                    onLongClick = {
                                        InteractionGuard.appLongPressAt = System.currentTimeMillis()
                                        onLongPressApp(app)
                                    }) {
                                    onDismiss()
                                    launchApp(context, app) }
                                .padding(vertical = 8.dp, horizontal = 2.dp)) {
                            val searchIcon = displayIconOf(app)
                            if (searchIcon != null) Image(searchIcon, null, Modifier.size(searchIconDp.dp).clip(currentIconShape()))
                            else Box(Modifier.size(searchIconDp.dp).clip(currentIconShape())
                                .background(LocalDuoTheme.current.onSheet.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                                Text(app.label.take(1), color = LocalDuoTheme.current.onSheet, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.a11yClear())
                            }
                            Text(app.label, color = LocalDuoTheme.current.onSheet, fontSize = 12.sp,
                                lineHeight = 16.sp, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 5.dp).height(18.dp)
                                    .a11yClear())
                        }
                    }
                    repeat(columns - rowApps.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** v13 Samsung-Settings-style coloured category icon colours. */
fun settingsCategoryColour(id: String): Color = when (id) {
    "appearance" -> Color(0xFF00A6A6)
    "layout" -> Color(0xFF3B82F6)
    "dock" -> Color(0xFF7C5CFF)
    "gestures" -> Color(0xFFFF8A00)
    "discover" -> Color(0xFF00A651)
    "island" -> Color(0xFF5B5BD6)
    "search" -> Color(0xFF4285F4)
    "hidden" -> Color(0xFF546E7A)
    "ai" -> Color(0xFF8E44AD)
    "wallpaper" -> Color(0xFFE91E63)
    "home" -> Color(0xFF3B82F6)
    "library" -> Color(0xFF546E7A)
    "privacy" -> Color(0xFF00897B)
    else -> Color(0xFF607D8B)
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun SettingsScreen(prefs: Prefs, isDefaultHome: Boolean, homeStatusMessage: String?,
                   initialSection: String? = null,
                   sectionRequestNonce: Int = 0,
                   onRequestHomeRole: () -> Unit, onCustomiseDock: () -> Unit = {},
                   onInterests: () -> Unit = {}, onOpenSearch: () -> Unit = {},
                   onHiddenApps: () -> Unit = {},
                   onRunSetupWizard: () -> Unit = {},
                   onOpenTutorial: () -> Unit = {},
                   onTestIsland: () -> Unit = {}, onBack: () -> Unit) {
    // v12: full-screen settings organised like One UI / Android Settings —
    // a searchable category list first, then one sub-page per category.
    // (v11 was one long sheet of cards; Barnabas asked for straight to
    // full screen with proper organisation.)
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    val scope = rememberCoroutineScope()
    var wallpaperMessage by remember { mutableStateOf<String?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()) { }
    val wallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                applyWallpaperFromUri(context, uri, prefs.wallpaperTarget) }
            if (ok) prefs.updateUseWallpaper(true)
            wallpaperMessage = if (ok) "Wallpaper set (centre-cropped to your screen)"
                else "Couldn't set that image as wallpaper."
        }
    }
    // v55 settings rework: nested submenus (top -> leaf),
    // one short topic per screen. Deep links are paths.
    // v60: saveable, so returning from Discover
    // interests lands back on the Discover menu instead
    // of Settings root (the dest switch disposed this
    // composition and forgot section/sub).
    var section by androidx.compose.runtime.saveable.rememberSaveable {
        mutableStateOf(resolveSettingsPath(initialSection).first) }
    var sub by androidx.compose.runtime.saveable.rememberSaveable {
        mutableStateOf(resolveSettingsPath(initialSection).second) }
    // v195: third level inside the Intent Engine leaf
    // — its five canonical children (SettingsTree
    // intentEngineChildren). Null = the child menu.
    var intentPage by androidx.compose.runtime.saveable.rememberSaveable {
        mutableStateOf(intentPageForRequest(initialSection)) }
    var appliedRequestNonce by androidx.compose.runtime.saveable
        .rememberSaveable { mutableIntStateOf(-1) }
    // Refresh permission statuses (overlay, notification access) on return
    // from Android settings.
    var resumeTick by remember { mutableStateOf(0) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var settingsQuery by remember { mutableStateOf("") }
    // v58 (Barney): generic Settings entry resets to the
    // main page — explicit root must not auto-select
    // Appearance in two-pane or keep search/keyboard.
    var explicitRoot by androidx.compose.runtime.saveable.rememberSaveable {
        mutableStateOf(initialSection == null ||
            initialSection == "root") }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    // v13 Samsung Settings layout: two panes on the inner screen
    // (categories left, detail right), single pane on the cover screen.
    val twoPane = LocalConfiguration.current.smallestScreenWidthDp >= 600 &&
        LocalConfiguration.current.screenWidthDp >= 720
    // v55 (Barney): a settings request always wins over
    // wherever Settings was left — even the same section
    // again (nonce), and even from another destination.
    // Generic "root" returns to the category list.
    LaunchedEffect(initialSection, sectionRequestNonce) {
        // v60: apply each request once; recomposing after
        // Interests must not replay it and reset to root.
        if ((sectionRequestNonce > 0 || initialSection != null) &&
            appliedRequestNonce != sectionRequestNonce) {
            appliedRequestNonce = sectionRequestNonce
            val path = resolveSettingsPath(initialSection)
            section = path.first; sub = path.second
            intentPage = intentPageForRequest(initialSection)
            explicitRoot = path.first == null
            settingsQuery = ""
            focusManager.clearFocus()
        }
    }
    LaunchedEffect(twoPane, section, explicitRoot) {
        if (twoPane && section == null && !explicitRoot)
            section = "appearance"
    }
    // Leaving the Intent Engine leaf forgets which
    // child was open — re-entering starts at the menu.
    LaunchedEffect(section, sub) {
        if (!(section == "privacy" && sub == "intent"))
            intentPage = null
    }
    // Back goes up one level: Intent child -> Intent
    // menu -> leaf -> submenu -> top list.
    BackHandler(enabled = sub == "intent" && intentPage != null) {
        intentPage = null }
    BackHandler(enabled = sub != null &&
        !(sub == "intent" && intentPage != null)) { sub = null }
    BackHandler(enabled = sub == null && section != null && !twoPane) {
        section = null }
    // Top categories from the settings tree (SettingsTree.kt).
    val categories = settingsTree.map {
        listOf(it.id, it.glyph, it.title, it.subtitle, it.keywords) }
    @Composable
    fun CategoryPane(modifier: Modifier = Modifier, showHeader: Boolean) {
        // v13 design rule: search sits at the BOTTOM for reachability
        // (like Samsung Settings in Barnabas's screenshot); the category
        // list scrolls above it.
        Column(modifier.padding(horizontal = 16.dp)) {
            if (showHeader) Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)) {
                SmallRoundButton("\u2039") { onBack() }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(tr("Boo(k) Settings"), color = theme.onSheet,
                        fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                    Text(tr("Launcher for foldables — and every other phone"),
                        color = theme.onSheet.copy(alpha = .65f), fontSize = 13.sp)
                }
            }
            Column(Modifier.weight(1f)
                .verticalScrollWithEdgeFade()) {
            Spacer(Modifier.height(14.dp))
            val q = settingsQuery.trim().lowercase()
            if (q.isNotEmpty()) {
                SettingsSearchResults(settingsQuery,
                    onPick = { top, leaf ->
                        section = top; sub = leaf; settingsQuery = ""
                        explicitRoot = false; focusManager.clearFocus()
                    },
                    onBrowseAll = { settingsQuery = "" })
            } else {
                val shown = categories
                Surface(shape = RoundedCornerShape(24.dp), color = theme.chipBg,
                    modifier = Modifier.fillMaxWidth()
                        .border(1.dp, theme.border, RoundedCornerShape(24.dp))
                        .frostedGlass(theme, 24f)) {
                    Column {
                        shown.forEachIndexed { idx, (id, glyph, title, subtitle, _) ->
                            if (idx > 0) Box(Modifier.fillMaxWidth()
                                .padding(start = 68.dp).height(1.dp)
                                .background(theme.border))
                            Row(verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                                    .background(if (twoPane && section == id)
                                        theme.accent.copy(alpha = .16f)
                                        else Color.Transparent)
                                    .clickable { section = id; sub = null; explicitRoot = false }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .a11yMergedButton(
                                        a11yJoinDescription(listOf(
                                            tr(title),
                                            tr(subtitle))),
                                        selected = if (twoPane &&
                                                section == id) true
                                            else null) {
                                        section = id; sub = null
                                        explicitRoot = false }) {
                                Surface(shape = CircleShape,
                                    color = settingsCategoryColour(id),
                                    modifier = Modifier.size(40.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        DuoGlyph(glyph, Color.White, 21.dp)
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(tr(title), color = theme.onSheet,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold)
                                    Text(tr(subtitle),
                                        color = theme.onSheet.copy(alpha = .65f),
                                        fontSize = 13.sp)
                                }
                                DuoGlyph("chevron",
                                    theme.onSheet.copy(alpha = .45f), 19.dp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = settingsQuery,
                onValueChange = { settingsQuery = it },
                placeholder = { Text(tr("Search settings"),
                    color = theme.onSheet.copy(alpha = .55f)) },
                leadingIcon = { DuoGlyph("search",
                    theme.onSheet.copy(alpha = .7f), 19.dp) },
                trailingIcon = if (settingsQuery.isNotEmpty()) {
                    { Box(Modifier.size(36.dp).clip(CircleShape)
                        .clickable { settingsQuery = "" }
                        .a11yMergedButton(tr("Clear search")) {
                            settingsQuery = "" },
                        contentAlignment = Alignment.Center) {
                        DuoGlyph("close",
                            theme.onSheet.copy(alpha = .7f), 17.dp) } }
                } else null,
                keyboardOptions = KeyboardOptions(
                    imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                    onSearch = { focusManager.clearFocus() }),
                shape = RoundedCornerShape(50), singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = theme.onSheet,
                    unfocusedTextColor = theme.onSheet,
                    cursorColor = theme.onSheet,
                    focusedBorderColor = theme.onSheet.copy(alpha = .35f),
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = theme.chipBg,
                    unfocusedContainerColor = theme.chipBg))
            Spacer(Modifier.height(14.dp))
        }
    }
    @Composable
    fun DetailPane(modifier: Modifier = Modifier) {
        val detailScroll = remember(section, sub, sectionRequestNonce) {
            androidx.compose.foundation.ScrollState(0) }
        // v154: opaque detail surface + direct switch
        // (no crossfade) so old/new menu text can
        // never overlap during a transition.
        Column(modifier.background(theme.sheetSolid)
            .verticalScrollEdgeFade(detailScroll, bottomFadeDp = 60f)
            .verticalScroll(detailScroll)
            .padding(horizontal = 16.dp)) {
            val current = categories.firstOrNull { it[0] == section }
            val leaf = settingsLeaf(section, sub)
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)) {
                // Back up one level: leaf -> submenu -> top list.
                // Two-pane keeps its category-pane back at top
                // level, but a leaf always gets its own back.
                if (!twoPane || sub != null) {
                    SmallRoundButton("\u2039") {
                        if (sub == "intent" && intentPage != null)
                            intentPage = null
                        else if (sub != null) sub = null
                        else if (section != null) section = null
                        else onBack() }
                    Spacer(Modifier.width(12.dp))
                }
                Column {
                    Text(tr(if (sub == "intent" && intentPage != null)
                            intentChild(intentPage)?.title
                                ?: leaf?.title ?: current?.get(2)
                                ?: "Settings"
                        else leaf?.title ?: current?.get(2)
                            ?: "Settings"),
                        color = theme.onSheet, fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold)
                    Text(if (leaf != null && current != null)
                            "${tr(current[2])} \u203a ${tr(leaf.title)}" +
                                if (sub == "intent" &&
                                    intentPage != null)
                                    " \u203a " + tr(intentChild(
                                        intentPage)?.title ?: "")
                                else ""
                        else tr(current?.get(3)
                            ?: "A home screen that fits any phone"),
                        color = theme.onSheet.copy(alpha = .65f),
                        fontSize = 13.sp)
                }
            }
        if (section == null) {
            Spacer(Modifier.height(18.dp))
            Surface(shape = RoundedCornerShape(24.dp),
                color = theme.chipBg,
                modifier = Modifier.fillMaxWidth()
                    .border(1.dp, theme.border,
                        RoundedCornerShape(24.dp))
                    .frostedGlass(theme, 24f)) {
                Column(Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    DuoGlyph("gear", theme.accent, 44.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(tr("Boo(k) Settings"), color = theme.onSheet,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold)
                    Text(tr("Choose a category on the left — or jump straight in:"),
                        color = theme.onSheet.copy(alpha = .65f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp))
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement =
                            Arrangement.spacedBy(10.dp)) {
                        listOf("appearance" to "Appearance",
                            "home" to "Home screen",
                            "discover" to "Discover").forEach {
                                (id, label) ->
                            Surface(shape = RoundedCornerShape(50),
                                color = theme.accent.copy(alpha = .16f),
                                modifier = Modifier
                                    .border(1.dp, theme.accent
                                        .copy(alpha = .5f),
                                        RoundedCornerShape(50))
                                    .clickable {
                                        section = id; sub = null
                                        explicitRoot = false }) {
                                Text(tr(label), color = theme.onSheet,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(
                                        horizontal = 16.dp,
                                        vertical = 9.dp))
                            }
                        }
                    }
                }
            }
        }
        // Submenu level: short list, one topic per leaf.
        if (section != null && sub == null)
            settingsTop(section)?.let { top ->
                SettingsSubmenuList(top) { sub = it }
            }
        if (section == "home" && sub in listOf("layout", "clock"))
            SettingsCard("layout",
                if (sub == "clock") "Clock & glance"
                else tr("Layout & pages")) {
            if (sub == "layout") {
            // v26: foldable-only rows hidden on a slab phone.
            val foldable = DeviceForm.isFoldableOrLarge(LocalContext.current)
            if (foldable) VisualChoice("Inner-screen layout",
                listOf("book" to "Book", "full" to "Full screen"),
                if (prefs.bookMode) "book" else "full",
                columns = 2,
                preview = { LayoutPreview(it == "book") }) {
                prefs.setBook(it == "book") }
            if (foldable) SettingSwitch("Book centre divider",
                "",
                prefs.bookDivider) { prefs.updateBookDivider(it) }
            if (foldable && prefs.bookDivider) {
                VisualChoice("Divider style",
                    listOf("spine" to "Soft spine", "hairline" to "Hairline",
                        "dotted" to "Dotted", "accent" to "Accent",
                        "thick" to "Thicker"),
                    prefs.bookDividerStyle, columns = 3,
                    preview = { DividerPreview(it) }) {
                    prefs.updateBookDividerStyle(it) }
            }
            // v84 ROOT CAUSE (Dávid, slab): Settings
            // always edited Canonical, but a bottom
            // dock runs the BottomDock system (5x5),
            // so 8x8 here changed nothing on home.
            // Edit the layout system on screen now.
            GridSizeControls(prefs, prefs.activeLayout)
            
            SettingSwitch("Show app labels", "", prefs.showLabels) { prefs.setLabels(it) }
            }
            if (sub == "clock") {
            SettingSwitch("Home clock",
                "",
                prefs.showClock) { prefs.updateShowClock(it) }
            // Dependent toggles collapse away when the clock is off.
            AnimatedVisibility(visible = prefs.showClock,
                enter = expandVertically(tween(260)) + fadeIn(tween(220)),
                exit = shrinkVertically(tween(240)) + fadeOut(tween(180))) {
            Column {
            ClockStylePicker(prefs)
            SettingSwitch("Weather under the clock",
                "Uses approximate location only.",
                prefs.showWeather) { v ->
                prefs.updateShowWeather(v)
                if (v) permissionLauncher.launch(
                    arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION))
            }
            SettingSwitch("At a glance info under the clock",
                "Your next event, battery warnings and next alarm.",
                prefs.showGlance) { v ->
                prefs.updateShowGlance(v)
                if (v) permissionLauncher.launch(
                    arrayOf(android.Manifest.permission.READ_CALENDAR))
            }
            }
            }
            }
        }

        if (section == "home" && sub == "dock")
            SettingsCard("dock", "Dock") {
            DockSettingsSection("Position & apps",
                when (prefs.dockPosition) {
                    "left" -> "Left"; "right" -> "Right"
                    else -> "Bottom" },
                initiallyOpen = true) {
            VisualChoice("Dock position",
                listOf("left" to "Left", "bottom" to "Bottom",
                    "right" to "Right"), prefs.dockPosition,
                columns = 3,
                preview = { DockPreview(it, prefs.dockSize) }) {
                prefs.updateDockPosition(it) }
            if (prefs.dockPosition != "bottom") {
            // v119: side dock height for tall phones;
            // taskbar + trigger follow. Slider with
            // live mini-rail preview; also draggable
            // on the rail in page edit.
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment =
                    Alignment.CenterVertically,
                horizontalArrangement =
                    Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Side dock height"),
                        color = theme.onSheet,
                        fontSize = 16.sp)
                    val dockBiasLimit = sideDockBiasLimit(
                        LocalConfiguration.current
                            .screenHeightDp)
                    Slider(value = sideDockBiasForSurface(
                            prefs.sideDockBias,
                            LocalConfiguration.current
                                .screenHeightDp),
                        onValueChange = {
                            prefs.updateSideDockBias(it) },
                        valueRange = -dockBiasLimit..
                            dockBiasLimit,
                        steps = 38)
                }
                Box(Modifier.width(28.dp).height(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(theme.nestedCardBg)
                    .border(1.dp,
                        theme.onSheet.copy(alpha = .22f),
                        RoundedCornerShape(14.dp)),
                    contentAlignment = BiasAlignment(0f,
                        prefs.sideDockBias)) {
                    Box(Modifier.width(14.dp)
                        .height(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(theme.accent))
                }
            }
            // v121 (Barney): reset also in main Dock
            // settings, not only page-edit menu.
            Spacer(Modifier.height(8.dp))
            DuoChip(tr("Reset position & height"), false) {
                prefs.resetDockPositionAndHeight() }
            }
            Spacer(Modifier.height(12.dp))
            // v91 (Barney): Automatic dock is just a
            // reset button, not an always-on mode.
            // Customise is the dock; Reset replaces it
            // with Boo(k)'s picks once (confirmation
            // first), then it stays put.
            var confirmResetDock by remember {
                mutableStateOf(false) }
            Row(horizontalArrangement =
                    Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(
                    androidx.compose.foundation.layout
                        .IntrinsicSize.Max)) {
                listOf(
                    Triple(true, "Customise dock apps",
                        "You choose your dock apps"),
                    Triple(false, "Reset dock",
                        "Boo(k) picks your dock apps once")
                ).forEach { (custom, label, subtitle) ->
                    Column(Modifier.weight(1f).fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(theme.nestedCardBg)
                        .border(1.dp,
                            theme.onSheet.copy(alpha = .22f),
                            RoundedCornerShape(18.dp))
                        .clickable {
                            Haptics.toggle()
                            if (custom) onCustomiseDock()
                            else confirmResetDock = true
                        }
                        .padding(12.dp)) {
                        Text(tr(label), color = theme.onSheet,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold)
                        Text(tr(subtitle),
                            color = theme.onSheet
                                .copy(alpha = .68f),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
            if (confirmResetDock) AlertDialog(
                onDismissRequest = { confirmResetDock = false },
                containerColor = theme.sheetSolid,
                title = { Text(tr("Reset dock?"),
                    color = theme.onSheet) },
                text = { Text(tr("Your dock will be replaced with Boo(k)'s picks. You can customise it again any time."),
                    color = theme.onSheet.copy(alpha = .8f)) },
                confirmButton = {
                    TextButton(onClick = {
                        val cached = AppCache.apps
                        if (!cached.isNullOrEmpty()) {
                            prefs.resetDock(cached)
                            confirmResetDock = false
                            Haptics.dropSuccess()
                            Toast.makeText(context,
                                tr("Dock reset"),
                                Toast.LENGTH_SHORT).show()
                        } else scope.launch {
                            val loaded = withContext(
                                Dispatchers.IO) {
                                loadApps(context) }
                            prefs.resetDock(loaded)
                            confirmResetDock = false
                            Haptics.dropSuccess()
                            Toast.makeText(context,
                                tr("Dock reset"),
                                Toast.LENGTH_SHORT).show()
                        }
                    }) { Text(tr("Reset dock"),
                        color = theme.link) } },
                dismissButton = {
                    TextButton(onClick = {
                        confirmResetDock = false }) {
                        Text(tr("Cancel"),
                            color = theme.onSheet) } })
            }
            DockSettingsSection("Behaviour", "",
                initiallyOpen = true) {
            // v89 order: how many first, then what fills them,
            // look (frameless) last.
            Row(Modifier.fillMaxWidth()
                .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement =
                    Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(if (prefs.dockSmartFill)
                            tr("Total icons incl. smart fill")
                        else tr("Total dock icons (smart fill off)"),
                        color = theme.onSheet, fontSize = 16.sp)
                    DockSizePicker(prefs.dockSize) {
                        prefs.updateDockSize(it) }
                }
                DockPreview(prefs.dockPosition, prefs.dockSize)
            }
            SettingSwitch("Smart fill empty dock slots",
                "",
                prefs.dockSmartFill) { prefs.updateDockSmartFill(it) }
            SettingSwitch("Recent apps in dock",
                "",
                prefs.dockRecents) { prefs.updateDockRecents(it) }
            SettingSwitch("Frameless dock & search", "",
                prefs.dockFrameless) {
                prefs.updateDockFrameless(it) }
            }
            DockSettingsSection("Search buttons",
                when (prefs.searchButtonStyle) {
                    "fused" -> "Fused with dock"
                    "hidden" -> "Hidden"
                    else -> "Separate" }) {
            // v77 (Dávid): separate pill / fused into
            // dock / hidden visual search buttons.
            VisualChoice("Search buttons",
                listOf("separate" to "Separate",
                    "fused" to "Fused with dock",
                    "hidden" to "Hidden"),
                prefs.searchButtonStyle, columns = 3,
                preview = { DuoGlyph("search",
                    theme.onSheet, 24.dp) }) {
                prefs.updateSearchButtonStyle(it) }
            if (prefs.searchButtonStyle == "hidden") Text(
                tr("Search buttons are hidden. Open search with a swipe gesture: Settings, Gestures & haptics, set a swipe to Search."),
                color = theme.onSheet.copy(alpha = .68f),
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 4.dp))
            }
            // v75 (Barney: Dock menu looks off): Taskbar
            // is its own collapsible sub-card — header
            // row with state, toggle + summon inside.
            var taskbarShowcase by remember {
                mutableStateOf(false) }
            if (taskbarShowcase) TaskbarShowcaseDialog(
                effectiveDockPosition(context,
                    prefs.dockPosition)) {
                taskbarShowcase = false
                prefs.markTaskbarShowcaseSeen() }
            DockSettingsSection("Taskbar",
                if (prefs.taskbarEnabled) "On" else "Off",
                initiallyOpen = prefs.taskbarEnabled) {
                SettingSwitch("Taskbar",
                    "Needs permission to display over other apps.",
                    prefs.taskbarEnabled) { on ->
                    prefs.updateTaskbarEnabled(on)
                    if (on && !prefs.taskbarShowcaseSeen)
                        taskbarShowcase = true
                    if (on) {
                        if (android.provider.Settings.canDrawOverlays(context))
                            TaskbarOverlayService.start(context)
                        else {
                            val i = Intent(
                                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + context.packageName))
                            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            try { context.startActivity(i) } catch (e: Exception) { }
                        }
                    } else TaskbarOverlayService.stop(context)
                }
                if (prefs.taskbarEnabled) {
                    if (DeviceForm.isGenuineFoldable(context))
                    VisualChoice("Taskbar screens",
                        listOf("both" to "Both screens",
                            "inner" to "Inner only",
                            "outer" to "Outer only"),
                        prefs.taskbarScreens, columns = 3,
                        preview = { DuoGlyph("dock", theme.onSheet, 24.dp) }) {
                        prefs.updateTaskbarScreens(it)
                        TaskbarOverlayService.stop(context)
                        TaskbarOverlayService.start(context)
                    }
                    // v90 (Barney): summoning is
                    // automatic — side dock tap+swipe,
                    // bottom follows navigation mode.
                    // No summon setting to get wrong;
                    // just say what happens here.
                    Text(tr(if (effectiveDockPosition(context,
                        prefs.dockPosition) == "bottom")
                            "Bottom taskbar: tap the handle above the navigation bar or swipe up from it to open it. Swiping up from the very edge stays the system home gesture."
                    else
                        "Side taskbar: tap the handle or swipe it inwards to open it."),
                        color = theme.onSheet.copy(alpha = .68f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 4.dp))
                    // v135 conflict helper: ask, never
                    // pretend to detect OEM edge handles.
                    SettingSectionTitle(
                        "Using Samsung Edge panels or One Hand Operation+?")
                    Text(tr("Boo(k) cannot see those handles. If they collide, move Boo(k)'s taskbar handle here. The taskbar itself still opens exactly where your dock is."),
                        color = theme.onSheet.copy(alpha = .68f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 4.dp))
                    VisualChoice("Taskbar handle edge",
                        listOf("dock" to "Default",
                            "left" to "Left",
                            "right" to "Right",
                            "bottom" to "Bottom"),
                        prefs.taskbarHandleEdge, columns = 4,
                        preview = { DuoGlyph("dock",
                            theme.onSheet, 24.dp) }) {
                        prefs.updateTaskbarHandleEdge(it)
                        TaskbarOverlayService.stop(context)
                        TaskbarOverlayService.start(context) }
                    Text(tr("Move handle along edge"),
                        color = theme.onSheet.copy(alpha = .68f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp))
                    Row(verticalAlignment =
                            Alignment.CenterVertically) {
                        Slider(value =
                                prefs.taskbarHandleOffsetDp.toFloat(),
                            onValueChange = {
                                prefs.updateTaskbarHandleOffsetDp(
                                    it.toInt()) },
                            onValueChangeFinished = {
                                TaskbarOverlayService.stop(context)
                                TaskbarOverlayService.start(context) },
                            valueRange = -240f..240f, steps = 47,
                            modifier = Modifier.weight(1f))
                        Text("${prefs.taskbarHandleOffsetDp}dp",
                            color = theme.onSheet, fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(56.dp),
                            textAlign = androidx.compose.ui.text
                                .style.TextAlign.End)
                    }
                    SettingSwitch("Tap only (no swipe)", "",
                        prefs.taskbarHandleTapOnly) {
                        prefs.updateTaskbarHandleTapOnly(it) }
                    Text(tr("Handle opacity"),
                        color = theme.onSheet.copy(alpha = .68f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp))
                    Slider(value = prefs.taskbarHandleOpacity,
                        onValueChange = {
                            prefs.updateTaskbarHandleOpacity(it) },
                        valueRange = 0.10f..0.70f, steps = 11)
                    VisualChoice("Handle size",
                        listOf("small" to "Small",
                            "standard" to "Default",
                            "large" to "Large"),
                        prefs.taskbarHandleSize, columns = 3,
                        preview = { DuoGlyph("dock",
                            theme.onSheet, 24.dp) }) {
                        prefs.updateTaskbarHandleSize(it)
                        TaskbarOverlayService.stop(context)
                        TaskbarOverlayService.start(context) }
                    OutlinedButton(onClick = {
                        prefs.resetTaskbarHandle()
                        TaskbarOverlayService.stop(context)
                        TaskbarOverlayService.start(context)
                    }, shape = RoundedCornerShape(50)) {
                        Text(tr("Reset handle"),
                            color = theme.onSheet) }
                }
            }
            // v138 (audit must-fix 10): fold posture.
            // Honest copy: Flex panel itself cannot be
            // detected; half-opened tabletop is proxy.
            if (DeviceForm.isGenuineFoldable(context))
            DockSettingsSection("Fold posture",
                if (prefs.foldPostureAvoid)
                    "Avoid hinge/Flex" else "Keep positions") {
                VisualChoice("Fold posture",
                    listOf("avoid" to "Avoid hinge/Flex",
                        "keep" to "Keep positions"),
                    if (prefs.foldPostureAvoid) "avoid"
                    else "keep", columns = 2,
                    preview = { DuoGlyph("dock",
                        theme.onSheet, 24.dp) }) {
                    prefs.updateFoldPostureAvoid(
                        it == "avoid") }
                Text(tr("Half-open like a laptop or a book, Boo(k) keeps the dock, search, taskbar handle, capsule and Undo pill out of the hinge and the lower Flex half. Boo(k) cannot see Samsung's Flex panel itself, so it uses the half-opened tabletop posture as the signal. Flat, cover screen and slab phones never move."),
                    color = theme.onSheet.copy(alpha = .68f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 4.dp))
            }
        }

        if (section == "appearance" &&
            sub in listOf("theme", "icons", "dots", "language"))
            SettingsCard("appearance",
                when (sub) { "icons" -> "Icons"
                    "dots" -> "Notification dots"
                    "language" -> "Language"
                    else -> "Theme" }) {
            if (sub == "language") LanguageSettings(prefs)
            if (sub == "theme") {
            ThemeChooser(prefs)
            
            }
            if (sub == "icons") IconStyleSettings(prefs)
            if (sub == "theme") {
            // v215 (audit L3): one name everywhere —
            // "Element darkness" (the leaf subtitle and
            // the pref already used it).
            SettingSectionTitle("Element darkness")
            Text(tr("Darkens the dock, search bar, tiles and capsule."),
                color = theme.onSheet.copy(alpha = .6f),
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 4.dp))
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Slider(value = prefs.elementDarkness,
                    onValueChange = { prefs.updateElementDarkness(it) },
                    valueRange = 0f..0.6f, steps = 11,
                    modifier = Modifier.weight(1f))
                Text(tr("${(prefs.elementDarkness / 0.6f * 100).toInt()}%"),
                    color = theme.onSheet, fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.width(44.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End)
            }
            // v57 (Barney): the old Dock/Search word pills
            // looked like buttons — he asked what they were.
            // Now an obvious labelled preview: a mini dock
            // with icon dots and a mini search pill, both
            // darkening live with the slider. Not clickable.
            Text(tr("Preview"), color = theme.onSheet.copy(alpha = .6f),
                fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.height(40.dp)
                    .clip(RoundedCornerShape(50))
                    .background(theme.dockBg)
                    .border(1.dp, theme.border, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    listOf(Color(0xFF34C759), Color(0xFF4DA3FF),
                        Color(0xFFFF9F0A), Color(0xFFBF5AF2)).forEach { c ->
                        Box(Modifier.size(20.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(c)) }
                }
                Row(Modifier.weight(1f).height(40.dp)
                    .clip(RoundedCornerShape(50))
                    .background(theme.searchBarBg)
                    .border(1.dp, theme.border, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    DuoGlyph("search", theme.onSheet.copy(alpha = .8f), 16.dp)
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f).height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(theme.onSheet.copy(alpha = .35f)))
                }
            }
            }
            if (sub == "theme") {
            // v215 (theme parity L4): the Browser's
            // Accessibility switches live with Theme in
            // the merged Appearance group. All default
            // off = the settled behaviour.
            SettingSectionTitle("Accessibility")
            SettingSwitch("Large text",
                "Makes text in Boo(k) bigger.",
                prefs.largeText) {
                prefs.updateLargeText(it) }
            SettingSwitch("Reduce motion",
                "Collapses animations to instant, like turning system animations off.",
                prefs.reduceMotion) {
                prefs.updateReduceMotion(it) }
            SettingSwitch("Reduce transparency",
                "Makes sheets, the dock and the search bar near-opaque.",
                prefs.reduceTransparency) {
                prefs.updateReduceTransparency(it) }
            // Page text size (the Browser's web-page
            // control) named openly: it does not apply
            // to the Launcher, which follows the system
            // font size and Large text above.
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 6.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Page text size"),
                        color = theme.onSheet, fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold)
                    Text(tr("For web pages — set it in the Boo(k) Browser. The Launcher follows your system font size and Large text above."),
                        color = theme.onSheet.copy(alpha = .68f),
                        fontSize = 12.sp, lineHeight = 17.sp)
                }
            }
            }
            if (sub == "dots") {
            VisualChoice("Notification dots", listOf(
                "off" to "Off", "red" to "Red",
                "materialyou" to "Material You",
                "number" to "Number",
                "colour" to "App colour"),
                prefs.notificationDotStyle, columns = 3,
                preview = { DotPreview(it) }) {
                prefs.updateNotificationDotStyle(it) }
            
            if (!IslandState.connected.value)
                Text(tr("Notification access is not connected yet — grant it in Settings \u2192 Live Capsule to light the dots up."),
                    color = theme.link, fontSize = 12.sp,
                    modifier = Modifier.padding(top = 6.dp))
            }
        }

        if (section == "appearance" && sub == "wallpaper")
            SettingsCard("wallpaper", "Wallpaper") {
            SettingSwitch("Use Android wallpaper",
                "Off uses a bundled gradient instead.",
                prefs.useWallpaper) { prefs.updateUseWallpaper(it) }
            SettingSectionTitle("Wallpaper")
            Text(tr("Apply to"), color = theme.onSheet.copy(alpha = .68f), fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 4.dp))
            SegmentedChoice(null,
                listOf("home" to "Home only", "home_lock" to "Home + lock"),
                prefs.wallpaperTarget) { prefs.updateWallpaperTarget(it) }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    try {
                        val i = Intent(Intent.ACTION_SET_WALLPAPER)
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(i)
                    } catch (e: Exception) {
                        wallpaperMessage = "No system wallpaper picker found — pick an image instead."
                    }
                }, shape = RoundedCornerShape(50)) { Text(tr("System picker")) }
                OutlinedButton(onClick = { wallpaperPicker.launch("image/*") },
                    shape = RoundedCornerShape(50)) {
                    Text(tr("Pick image"), color = theme.onSheet) }
            }
            
            Text(tr("Bundled gradients"), color = theme.onSheet.copy(alpha = .75f),
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((id, label, colours) in bundledWallpapers) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    applyBundledWallpaper(context, id, prefs.wallpaperTarget) }
                                if (ok) prefs.updateUseWallpaper(true)
                                wallpaperMessage = if (ok) tr(label) + " " + tr("wallpaper set")
                                    else tr("Couldn't set") + " " + tr(label) + "."
                            }
                        }) {
                        Box(Modifier.size(width = 52.dp, height = 84.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.verticalGradient(listOf(
                                Color(colours.first), Color(colours.second))))
                            .border(1.dp, theme.border, RoundedCornerShape(12.dp)))
                        Text(tr(label), color = theme.onSheet.copy(alpha = .8f), fontSize = 11.sp,
                            modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
            wallpaperMessage?.let {
                Text(tr(it), color = theme.onSheet, fontSize = 13.sp,
                    modifier = Modifier.padding(top = 10.dp))
            }
        }

        if (section == "discover" &&
            sub in listOf("left", "sources", "interests"))
            SettingsCard("news",
                when (sub) { "sources" -> "Countries & sources"
                    "interests" -> "Interests & feed source"
                    else -> "Left page" }) {
            if (sub == "left") {
            VisualChoice("Left page",
                listOf("news" to "News",
                    "entertainment" to "Entertainment",
                    "combined" to "News + Ent.",
                    "widgets" to "Widgets", "off" to "Off"),
                prefs.leftPageMode, columns = 3,
                preview = { LeftPagePreview(it) }) {
                prefs.updateLeftPageMode(it) }
            if (prefs.leftPageMode == "entertainment" ||
                prefs.leftPageMode == "combined") {
                Spacer(Modifier.height(12.dp))
                SettingSectionTitle("Entertainment")
                
                SettingSwitch("Reddit",
                    "Subreddits matched to your interests, plus any you add.",
                    prefs.entertainmentRedditOn) {
                    prefs.updateEntertainmentRedditOn(it) }
                if (prefs.entertainmentRedditOn) {
                    var redditText by remember(prefs.entertainmentRedditSubs) {
                        mutableStateOf(prefs.entertainmentRedditSubs) }
                    OutlinedTextField(value = redditText,
                        onValueChange = { redditText = it },
                        label = { Text(tr("Your subreddits (comma-separated, optional)")) },
                        placeholder = { Text(tr("android, GalaxyFold, Poole")) },
                        singleLine = false, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        prefs.updateEntertainmentRedditSubs(redditText) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.padding(vertical = 6.dp)) {
                        Text(tr("Save subreddits")) }
                }
                SettingSwitch("YouTube",
                    "Channels matched to your interests, plus any you add.",
                    prefs.entertainmentYoutubeOn) {
                    prefs.updateEntertainmentYoutubeOn(it) }
                if (prefs.entertainmentYoutubeOn) {
                    var ytText by remember(prefs.entertainmentYoutubeChannels) {
                        mutableStateOf(prefs.entertainmentYoutubeChannels) }
                    OutlinedTextField(value = ytText,
                        onValueChange = { ytText = it },
                        label = { Text(tr("Your channel IDs (comma-separated, optional)")) },
                        placeholder = { Text(tr("UC… channel IDs, or paste a feed URL")) },
                        singleLine = false, modifier = Modifier.fillMaxWidth())
                    Text(tr("Channel ID: open the channel in a browser — ") +
                        tr("the ID starting UC… is in the address, or under About → Share channel. @handles can't be resolved without YouTube's API, so they are ignored."),
                        color = theme.onSheet.copy(alpha = .68f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 4.dp))
                    Button(onClick = {
                        prefs.updateEntertainmentYoutubeChannels(ytText) },
                        shape = RoundedCornerShape(50)) {
                        Text(tr("Save channels")) }
                }
                if (!prefs.entertainmentRedditOn &&
                    !prefs.entertainmentYoutubeOn) Text(
                    tr("Both are off, so Entertainment has nothing to show — turn at least one on."),
                    color = theme.onSheet, fontSize = 13.sp,
                    modifier = Modifier.padding(top = 8.dp))
                if (prefs.leftPageMode == "combined") {
                    Spacer(Modifier.height(10.dp))
                    Text(tr("Combined mix"), color = theme.onSheet,
                        fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    
                    OutlinedButton(onClick = { prefs.resetMix() },
                        shape = RoundedCornerShape(50)) {
                        Text(tr("Reset the mix"), color = theme.onSheet) }
                }
            }
            if (prefs.leftPageMode == "news" ||
                prefs.leftPageMode == "combined") {
            Spacer(Modifier.height(12.dp))
            }
            }
            // v59 (Barney video): sources/interests were
            // nested inside the left-page branch, so those
            // pages opened with only a header card — the
            // 75 countries + custom RSS were unreachable.
            if (sub == "sources") {
            SettingSectionTitle("Countries")
            
            CountryPicker(prefs)
            Spacer(Modifier.height(14.dp))
            SettingSectionTitle("News sources (pick any mix)")
            
            for (category in newsCategories) {
              if (newsSources.any { it.category == category &&
                    it.country in prefs.selectedCountries }) {
                Text(tr(category), color = theme.onSheet.copy(alpha = .75f), fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (src in newsSources.filter { it.category == category &&
                            it.country in prefs.selectedCountries }) {
                        val selected = src.id in prefs.selectedNewsSources
                        Surface(shape = RoundedCornerShape(50),
                            color = if (selected) theme.chipSelectedBg else theme.chipBg,
                            modifier = Modifier.clickable { prefs.toggleNewsSource(src.id) }) {
                            Text((if (selected) "✓ " else "") + src.label,
                                color = if (selected) theme.chipSelectedFg else theme.onSheet,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                }
              }
            }
            Spacer(Modifier.height(16.dp))
            CustomFeedsSettings(prefs)
            }
            if (sub == "interests") {
            VisualChoice("Discover source",
                listOf("feed" to "Native feed", "homepage" to "Homepage",
                    "news" to "News web", "app" to "Google app"),
                prefs.discoverSource, columns = 4,
                preview = { id ->
                    DuoGlyph(when (id) {
                        "homepage" -> "search"; "app" -> "apps"
                        else -> "news" },
                        theme.accent, 30.dp) }) {
                prefs.updateDiscoverSource(it) }
            Button(onClick = onInterests, shape = RoundedCornerShape(50)) {
                Text(tr("Discover interests & personalisation")) }
            
            }
        }

        if (section == "gestures" && sub == "gestures")
            SettingsCard("gesture", "Gestures") {
            SegmentedChoice("Page edit gesture",
                listOf("longpress" to "Long-press", "pinch" to "Pinch",
                    "both" to "Both", "off" to "Off"), prefs.editGesture) {
                prefs.updateEditGesture(it) }
            Text(tr("Android's own gestures always stay Android's. Pull gestures ignore the status bar, bottom system zone, assistant corners, extra fingers and widgets."),
                color = theme.onSheet.copy(alpha = .68f), fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 8.dp))
            Spacer(Modifier.height(12.dp))
            VisualChoice("Swipe down opens",
                listOf("notifications" to "Split 70/30",
                    "split5050" to "Split 50/50",
                    "notificationsOnly" to "Notifications",
                    "quicksettings" to "Quick settings",
                    "search" to "Search", "none" to "Off"),
                prefs.swipeDown, columns = 3,
                preview = { id -> GesturePreview("down", when (id) {
                    "quicksettings" -> "gear"; "search" -> "search"
                    else -> "news" }) }) {
                prefs.updateSwipeDown(it) }
            
            VisualChoice("Swipe up opens",
                listOf("drawer" to "App Library", "gemini" to "AI assistant",
                    "search" to "Search", "none" to "Off"),
                prefs.swipeUp, columns = 4,
                preview = { id -> GesturePreview("up", when (id) {
                    "gemini" -> "ai"; "search" -> "search"
                    else -> "apps" }) }) {
                prefs.updateSwipeUp(it) }
            VisualChoice("Double tap",
                listOf("lock" to "Lock", "search" to "Search",
                    "notifications" to "Notifications", "none" to "Nothing"),
                prefs.doubleTap, columns = 4,
                preview = { id -> DuoGlyph(when (id) {
                    "lock" -> "lock"; "search" -> "search"
                    "notifications" -> "news"; else -> "close" },
                    theme.accent, 28.dp) }) {
                prefs.updateDoubleTap(it) }
            VisualChoice("Capsule edge long-press",
                listOf("dismiss" to "Dismiss",
                    "minimise" to "Keep minimised",
                    "none" to "Nothing"),
                prefs.pancakeLongPress, columns = 3,
                preview = { id -> DuoGlyph(when (id) {
                    "dismiss" -> "close"
                    "minimise" -> "dock"
                    else -> "close" },
                    theme.accent, 28.dp) }) {
                prefs.updatePancakeLongPress(it) }
            Text(tr("Dismissed from capsule only. The notification stays in the shade."),
                color = theme.onSheet.copy(alpha = .68f), fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 4.dp))
            Text(tr("Accessibility: global actions only, no screen reading."),
                color = theme.onSheet.copy(alpha = .68f), fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 8.dp))
            Button(onClick = {
                val i = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(i)
            }, shape = RoundedCornerShape(50)) { Text(tr("Open accessibility settings")) }
            GestureStatsSettings()
        }

        if (section == "gestures" && sub == "haptics")
            SettingsCard("gesture", "Haptic feedback") {
            SettingSwitch("Haptic feedback",
                "Follows Android's touch vibration setting.",
                prefs.hapticFeedback) { prefs.updateHapticFeedback(it) }
            if (prefs.hapticFeedback) {
                VisualChoice("Intensity",
                    listOf("light" to "Light", "medium" to "Medium",
                        "strong" to "Strong"),
                    prefs.hapticIntensity, columns = 3,
                    preview = { HapticPreview(it) }) {
                    prefs.updateHapticIntensity(it)
                    Haptics.pickup() }
                OutlinedButton(onClick = { Haptics.dropSuccess() },
                    shape = RoundedCornerShape(50)) {
                    Text(tr("Test tap"), color = theme.onSheet) }
            }
        }

        if (section == "island" &&
            sub in listOf("behaviour", "overlay", "access"))
            SettingsCard("island",
                when (sub) { "overlay" -> "Over other apps"
                    "access" -> "Access & test"
                    else -> "Pop-ups" }) {
            if (sub == "behaviour") {
            SettingSwitch("Live Capsule pop-ups",
                "Silent notifications are never shown.",
                prefs.islandOn) { prefs.setIsland(it) }
            if (prefs.islandOn) SettingSwitch("Auto-extend new pop-ups",
                "",
                prefs.capsuleAutoExpand) {
                prefs.updateCapsuleAutoExpand(it) }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CapsulePreview("minimised")
                    Text(tr("Minimised"), fontSize = 11.sp,
                        color = theme.onSheet.copy(alpha = .7f)) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CapsulePreview("expanded")
                    Text(tr("Extended"), fontSize = 11.sp,
                        color = theme.onSheet.copy(alpha = .7f)) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CapsulePreview("pancake")
                    Text(tr("Edge"), fontSize = 11.sp,
                        color = theme.onSheet.copy(alpha = .7f)) }
            }
            
            }
            if (sub == "overlay") {
            SettingSwitch("Show over other apps",
                "Needs permission to display over other apps.",
                prefs.islandOverlay) { on ->
                prefs.updateIslandOverlay(on)
                if (on) {
                    if (!prefs.islandOn) prefs.setIsland(true)
                    if (android.provider.Settings.canDrawOverlays(context))
                        IslandOverlayService.start(context)
                    else {
                        val i = Intent(
                            android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + context.packageName))
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try { context.startActivity(i) } catch (e: Exception) { }
                    }
                } else IslandOverlayService.stop(context)
            }
            if (prefs.islandOverlay) {
                val granted = remember(resumeTick) { android.provider.Settings.canDrawOverlays(context) }
                Text(if (granted) tr("Display-over-apps permission granted.")
                     else tr("Permission not granted yet — tap below, allow \u201cDisplay over other apps\u201d for Boo(k), then come back."),
                    color = if (granted) theme.onSheet.copy(alpha = .72f) else theme.link,
                    fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp))
                if (!granted) OutlinedButton(onClick = {
                    val i = Intent(
                        android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + context.packageName))
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    try { context.startActivity(i) } catch (e: Exception) { }
                }, shape = RoundedCornerShape(50)) {
                    Text(tr("Grant display-over-apps permission"), color = theme.onSheet) }
            }
            }
            if (sub == "access") {
            Text(tr("Notification access"), color = theme.onSheet,
                fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(if (IslandState.connected.value) tr("Connected — Live Capsule pop-ups are live.")
                 else tr("Grant notification access so the Live Capsule can show incoming notifications. Nothing leaves the device."),
                color = theme.onSheet.copy(alpha = .72f), fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 6.dp))
            OutlinedButton(onClick = {
                val i = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(i)
            }, shape = RoundedCornerShape(50)) {
                Text(tr("Notification access settings"), color = theme.onSheet) }
            Spacer(Modifier.height(14.dp))
            Button(onClick = {
                if (!prefs.islandOn) prefs.setIsland(true)
                onTestIsland()
            }, shape = RoundedCornerShape(50)) { Text(tr("Send test notification")) }
            
            }
        }

        if (section == "library" && sub == "sorting")
            SettingsCard("layout", "Categories & sorting") {
            Text(tr("Sort apps and categories from Sort in the App Library."),
                color = theme.onSheet.copy(alpha = .72f), fontSize = 13.sp)
            Text(tr("Custom order: drag categories in the Library."),
                color = theme.onSheet.copy(alpha = .72f), fontSize = 13.sp,
                modifier = Modifier.padding(top = 6.dp))
            // v63: custom categories + moved-apps management.
            CategoriesSettingsSection(prefs)
        }
        if (section == "library" && sub == "hidden")
            SettingsCard("eyeOff", "Hidden apps") {
            
            SettingSwitch("Hidden apps category in App Library",
                "Off: long-press the App Library title to open it.",
                prefs.showHiddenCategory) { prefs.updateShowHiddenCategory(it) }
            SettingSwitch("Fingerprint / face unlock",
                "",
                prefs.hiddenBiometric) { prefs.updateHiddenBiometric(it) }
            
            Text(tr("Set or change the PIN inside Hidden apps (it asks on first open). The PIN is stored only as a salted hash."),
                color = theme.onSheet.copy(alpha = .68f), fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onHiddenApps, shape = RoundedCornerShape(50)) {
                Text(tr("Open hidden apps")) }
        }

        if (section == "search" && sub == "search")
            SettingsCard("search", "Boo(k) Search") {
            SearchProviderSettings(prefs)
            // v26: contacts + files in Boo(k) Search.
            var searchPermTick by remember { mutableIntStateOf(0) }
            val settingsPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()) {
                searchPermTick++ }
            val contactsOk = remember(searchPermTick) {
                hasContactsPermission(context) }
            val filesOk = remember(searchPermTick) {
                hasFilesPermission(context) }
            Text(tr("Contacts and files, on-device only."),
                color = theme.onSheet.copy(alpha = .72f), fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!contactsOk) OutlinedButton(onClick = {
                    settingsPermLauncher.launch(arrayOf(
                        Manifest.permission.READ_CONTACTS)) },
                    shape = RoundedCornerShape(50)) {
                    Text(tr("Allow contacts")) }
                if (!filesOk) OutlinedButton(onClick = {
                    settingsPermLauncher.launch(mediaPermissions()) },
                    shape = RoundedCornerShape(50)) {
                    Text(tr("Allow files")) }
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onOpenSearch, shape = RoundedCornerShape(50)) {
                Text(tr("Open Boo(k) Search")) }
            Spacer(Modifier.height(12.dp))
            Text(tr("Set it up in Good Lock"), color = theme.onSheet,
                fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(tr("1. Open Good Lock \u2192 One Hand Operation+.\n") +
                tr("2. Pick your side gesture (for example a long diagonal swipe).\n3. Choose Apps, then \u201cBoo(k) Search\u201d — it appears as its own app entry and as a shortcut on the Boo(k) icon.\nAny app that can launch shortcuts or activities can also use the action com.walhsys.foldduo.action.SEARCH."),
                color = theme.onSheet.copy(alpha = .72f), fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 6.dp))
            
        }

        if (section == "search" && sub == "assistant")
            SettingsCard("ai", "AI assistant") {
            AiAssistantSettings(prefs)
            
            Spacer(Modifier.height(10.dp))
            Button(onClick = { openAiAssistant(context, prefs.aiAssistant) },
                shape = RoundedCornerShape(50)) { Text(tr("Try it now")) }
        }

        // v156 taxonomy (HQ): sync and your data
        // belong to the Intent Engine menu — one
        // page, no duplicate leaves. Old
        // privacy/sync and privacy/data deep links
        // resolve here (SettingsTree pointers).
        if (section == "privacy" && sub == "wipe")
            SettingsCard("lock", "Wipe my data") {
            WipeSettings(prefs)
        }
        // v195 (menu-IA blueprint Part 4.2): the Intent
        // Engine leaf is a MENU of five children in
        // canonical order — For now & learning / Intent
        // Network / Intent Profile / Your data / Privacy
        // & wipe — replacing the v156 welded scroll
        // (suggestions + whole Sync page + prose "Your
        // data" + SafetyNet on one page). Every control
        // from that scroll lives on in exactly one
        // child; nothing was removed.
        if (section == "privacy" && sub == "intent" &&
            intentPage == null) {
            Surface(shape = RoundedCornerShape(24.dp),
                color = theme.chipBg,
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .border(1.dp, theme.border,
                        RoundedCornerShape(24.dp))
                    .frostedGlass(theme, 24f)) {
                Column {
                    intentEngineChildren.forEachIndexed {
                            idx, child ->
                        if (idx > 0) Box(Modifier.fillMaxWidth()
                            .padding(start = 68.dp).height(1.dp)
                            .background(theme.border))
                        Row(verticalAlignment =
                                Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                                .clickable {
                                    intentPage = child.id }
                                .padding(horizontal = 14.dp,
                                    vertical = 12.dp)
                                .a11yMergedButton(
                                    a11yJoinDescription(listOf(
                                        tr(child.title),
                                        tr(child.subtitle)))) {
                                    intentPage = child.id }) {
                            Surface(shape = CircleShape,
                                color = settingsCategoryColour(
                                    "privacy"),
                                modifier = Modifier.size(40.dp)) {
                                Box(contentAlignment =
                                    Alignment.Center) {
                                    DuoGlyph(child.glyph,
                                        Color.White, 21.dp)
                                }
                            }
                            Spacer(Modifier.size(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(tr(child.title),
                                    color = theme.onSheet,
                                    fontSize = 16.sp,
                                    fontWeight =
                                        FontWeight.SemiBold)
                                Text(tr(child.subtitle),
                                    color = theme.onSheet
                                        .copy(alpha = .65f),
                                    fontSize = 13.sp)
                            }
                            DuoGlyph("chevron",
                                theme.onSheet.copy(alpha = .45f),
                                19.dp)
                        }
                    }
                }
            }
        }
        if (section == "privacy" && sub == "intent" &&
            intentPage == "learning")
            SettingsCard("ai", "For now & learning") {
            IntentEngineSettings(prefs)
            // v195 (blueprint L3): learning's ONE home —
            // the outside-launcher learning sources live
            // here too, not on a separate leaf.
            Spacer(Modifier.height(20.dp))
            Text(tr("Learn from outside the launcher"),
                color = theme.onSheet,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp)
            Spacer(Modifier.height(6.dp))
            Button(onClick = onInterests,
                shape = RoundedCornerShape(50)) {
                Text(tr("Interests & learning toggles")) }
            Text(tr("On-device only. Turn sources off any time."),
                color = theme.onSheet.copy(alpha = .68f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp))
        }
        if (section == "privacy" && sub == "intent" &&
            intentPage == "network")
            SettingsCard("ai", "Intent Network") {
            SyncSettings(prefs)
        }
        if (section == "privacy" && sub == "intent" &&
            intentPage == "profile")
            SettingsCard("ai", "Intent Profile") {
            IntentProfileSettings(prefs)
        }
        if (section == "privacy" && sub == "intent" &&
            intentPage == "data")
            SettingsCard("ai", "Your data") {
            Text(tr("No account, ads or analytics. On-device only; network only for feeds, weather and searches you submit."),
                color = theme.onSheet.copy(alpha = .72f), fontSize = 13.sp,
                lineHeight = 19.sp)
            Spacer(Modifier.height(8.dp))
            Text(tr("Your data stays yours. Wipe it from every Boo(k) app and device anytime in Settings, Privacy & learning, Wipe my data."),
                color = theme.onSheet.copy(alpha = .72f),
                fontSize = 13.sp, lineHeight = 19.sp,
                modifier = Modifier.padding(top = 8.dp))
            // v137: changed-from-default, reset all
            // changed, named undo snapshots.
            SafetyNetSettings { top, leaf ->
                section = top; sub = leaf }
            Spacer(Modifier.height(16.dp))
            Text(tr("Export and import live under Intent Network › Backup & recovery — one home for the settings file, not two."),
                color = theme.onSheet.copy(alpha = .68f),
                fontSize = 12.sp, lineHeight = 17.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { intentPage = "network" },
                shape = RoundedCornerShape(50)) {
                Text(tr("Go to Intent Network"),
                    color = theme.onSheet) }
        }
        if (section == "privacy" && sub == "intent" &&
            intentPage == "wipe")
            SettingsCard("lock", "Privacy & wipe") {
            Text(tr("Forget what Intent learned, wipe synced data, or wipe everything and start again. Wipe always asks you to confirm it is you first, and wiping everything also asks you to type WIPE."),
                color = theme.onSheet.copy(alpha = .72f),
                fontSize = 13.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(12.dp))
            Button(onClick = { sub = "wipe" },
                shape = RoundedCornerShape(50)) {
                Text(tr("Open Wipe my data")) }
            Spacer(Modifier.height(16.dp))
            Text(tr("Your Boo(k) PIN — the same PIN for Hidden and Locked apps — lives with the apps it protects."),
                color = theme.onSheet.copy(alpha = .72f),
                fontSize = 13.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { sub = "locked" },
                shape = RoundedCornerShape(50)) {
                Text(tr("Open Locked apps"),
                    color = theme.onSheet) }
        }
        if (section == "privacy" && sub == "learning")
            SettingsCard("news", "Learning & interests") {
            // v195 (blueprint L3): learning has ONE home
            // — Intent Engine › For now & learning. This
            // leaf is a labelled jump row, not a second
            // copy of the controls.
            Text(tr("Learning now lives in the Intent Engine menu, with everything else Intent knows."),
                color = theme.onSheet.copy(alpha = .72f),
                fontSize = 13.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                sub = "intent"; intentPage = "learning"
            }, shape = RoundedCornerShape(50)) {
                Text(tr("Open For now & learning")) }
        }
        if (section == "about" && sub in listOf("default", "access"))
            SettingsCard("about",
                if (sub == "access") "Permissions & access"
                else tr("Default home app")) {
            if (sub == "default") {
            Text(if (isDefaultHome) tr("Boo(k) is your default home app.")
                 else tr("Tap below and Android will ask which home app to use."),
                color = theme.onSheet.copy(alpha = .8f), fontSize = 13.sp)
            if (homeStatusMessage != null) Text(tr(homeStatusMessage), color = theme.link,
                fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 10.dp)) {
                Button(onClick = onRequestHomeRole, shape = RoundedCornerShape(50)) {
                    Text(tr("Set as default home app")) }
                OutlinedButton(onClick = { openHomeSettings(context) },
                    shape = RoundedCornerShape(50)) {
                    Text(tr("Home settings"), color = theme.onSheet) }
            }
            }
            if (sub == "access") {
            Text(tr("Recent apps in dock"), color = theme.onSheet, fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp)
            val usageAccess = hasUsageAccess(context)
            Text(if (usageAccess) tr("Usage access granted — the dock shows genuinely recent apps.")
                 else tr("Grant usage access for recents from everywhere; until then the dock shows apps launched from Boo(k)."),
                color = theme.onSheet.copy(alpha = .72f), fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 6.dp))
            OutlinedButton(onClick = {
                try { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                catch (e: Exception) { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
            }, shape = RoundedCornerShape(50)) {
                Text(tr("Usage access settings"), color = theme.onSheet) }
            Spacer(Modifier.height(14.dp))
            Text(tr("Live Capsule notification access"), color = theme.onSheet,
                fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(if (IslandState.connected.value) tr("Connected — Live Capsule pop-ups are live.")
                 else tr("Grant notification access so the Live Capsule can show incoming notifications. Nothing leaves the device."),
                color = theme.onSheet.copy(alpha = .72f), fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 6.dp))
            OutlinedButton(onClick = {
                val i = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(i)
            }, shape = RoundedCornerShape(50)) {
                Text(tr("Notification access settings"), color = theme.onSheet) }
            }
        }

        if (section == "about" && sub == "support")
            SettingsCard("about", "Support Boo(k)") { SupportBook() }
        if (section == "about" && sub == "wizard")
            SettingsCard("about", "Setup wizard") {

            Spacer(Modifier.height(12.dp))
            Button(onClick = onRunSetupWizard, shape = RoundedCornerShape(50)) {
                Text(tr("Run setup wizard")) }
        }
        if (section == "about" && sub == "tutorial")
            SettingsCard("sparkle", "Tutorial") {
            Text(tr("Learn Boo(k) features"),
                color = theme.onSheet.copy(alpha = .72f),
                fontSize = 13.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onOpenTutorial, shape = RoundedCornerShape(50)) {
                Text(tr("Start tutorial")) }
        }
        if (section == "privacy" && sub == "locked")
            SettingsCard("lock", "Locked apps") {
            LockedAppsSettings(prefs)
        }
        if (section == "about" && sub == "changelog")
            SettingsCard("sparkle", "Changelog") {
            ChangelogList()
        }
        if (section == "about" && sub == "version") {
            Text("Boo(k) Launcher " + changelogEntries.first().version,
                color = theme.onSheet.copy(alpha = .55f), fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 14.dp))
        }
        if (section == "about" && sub == "battery")
            SettingsCard("check", "Battery exemption") {
            // v219 (S-BATT): the persistent home of
            // the exemption action — the one-time
            // prompt points here, and the state is
            // read live every time this card
            // composes, so granting (or revoking)
            // in system settings is reflected on
            // return.
            val battExempt = BatteryExemption
                .isExempt(context)
            Text(tr(batteryRowStateText(battExempt)),
                color = theme.onSheet.copy(alpha = .72f),
                fontSize = 13.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(12.dp))
            if (!battExempt) Button(onClick = {
                try { context.startActivity(
                    BatteryExemption.requestIntent(context)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e: Throwable) { }
            }, shape = RoundedCornerShape(50)) {
                Text(tr("Exempt Boo(k)")) }
            else OutlinedButton(onClick = {
                try { context.startActivity(
                    Intent(Settings
                        .ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e: Throwable) { }
            }, shape = RoundedCornerShape(50)) {
                Text(tr("Battery optimisation settings"),
                    color = theme.onSheet) }
        }
        if (section == "about" && sub == "diagnostics")
            SettingsCard("about", "Share diagnostics") {
            // v206: the DiagLog tail gets a door.
            // Until now it could only be shared
            // from the safe screen (after a crash),
            // so the v205 geometry evidence could
            // not actually be sent anywhere.
            // Sharing READS the log; it never
            // clears or resets it.
            Text(tr("Boo(k) records one line whenever the capsule window over other apps changes size. The log stays on this phone — tap below to send a copy to whoever is helping you."),
                color = theme.onSheet.copy(alpha = .72f),
                fontSize = 13.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                // Never-throw: diagnostics must
                // not be able to take Settings
                // down (DiagLog's own contract).
                try {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT,
                            tr("Boo(k) Launcher diagnostics"))
                        putExtra(Intent.EXTRA_TEXT,
                            diagnosticsShareText(
                                tr("Boo(k) Launcher diagnostics — the on-device log of capsule window changes."),
                                DiagLog.recent(context)))
                    }
                    context.startActivity(Intent.createChooser(
                        send, tr("Share diagnostics")))
                } catch (e: Throwable) { }
            }, shape = RoundedCornerShape(50)) {
                Text(tr("Share diagnostics")) }
        }
        // v137: per-section reset at the foot of
        // every leaf that owns portable settings.
        resetUnitForLeaf(section, sub)?.let { unit ->
            SettingsCard("refresh", unit.title) {
                ResetUnitCard(unit) } }
        Spacer(Modifier.height(24.dp))
        }
    }
    // v58 (Barney): imePadding — the bottom search bar and
    // its results ride above the keyboard like every other
    // launcher search bar, instead of hiding behind it.
    Box(Modifier.fillMaxSize().background(theme.sheetSolid)
        .statusBarsPadding().navigationBarsPadding()
        .imePadding()) {
        if (twoPane) Row(Modifier.fillMaxSize()) {
            CategoryPane(Modifier.width(320.dp).fillMaxHeight(), showHeader = true)
            Box(Modifier.width(1.dp).fillMaxHeight().background(theme.border))
            DetailPane(Modifier.weight(1f).fillMaxHeight())
        } else if (section == null) {
            CategoryPane(Modifier.fillMaxSize(), showHeader = true)
        } else {
            DetailPane(Modifier.fillMaxSize())
        }
    }
}

@Composable
fun SettingSwitch(title: String, subtitle: String, checked: Boolean, darkBg: Boolean = true, onChange: (Boolean) -> Unit) {
    // v136: the whole row is the switch (merged node,
    // Switch role + on/off state); the Switch below is
    // visual only. Same look, bigger target, and the
    // title/subtitle are read with the state.
    Row(verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch) {
                Haptics.toggle(); onChange(it) }
            .semantics(mergeDescendants = true) {
                contentDescription = a11yJoinDescription(
                    listOf(tr(title),
                        subtitle.takeIf { it.isNotBlank() }
                            ?.let { tr(it) })) }
            .padding(vertical = 7.dp)) {
        // v197: end padding reserves a clear zone
        // before the On/Off label + switch. Without
        // it a wrapped subtitle line could end flush
        // at the column edge and butt straight into
        // the state label ("...each other — noOn
        // pairing" on the Intent Network page,
        // Barney's v195 screenshot).
        Column(Modifier.weight(1f)
                .padding(end = 12.dp)) {
            Text(tr(title), color = LocalDuoTheme.current.onSheet, fontSize = 16.sp)
            if (subtitle.isNotBlank()) Text(tr(subtitle), color = LocalDuoTheme.current.onSheet.copy(alpha = .7f), fontSize = 12.sp)
        }
        Text(tr(if (checked) tr("On") else tr("Off")), fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = LocalDuoTheme.current.onSheet.copy(
                alpha = if (checked) .85f else .5f),
            modifier = Modifier.padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}



/* ------------------------------------------------------------------ */
/* v11: AI assistant choice + overlay launch, Discover interests UI.   */
/* ------------------------------------------------------------------ */

/** Known AI assistants: id -> (label, package candidates). Only installed
 *  ones (plus System default) are offered in settings. */
val aiAssistants: List<Triple<String, String, List<String>>> = listOf(
    Triple("gemini", "Gemini", listOf("com.google.android.apps.bard")),
    Triple("chatgpt", "ChatGPT", listOf("com.openai.chatgpt")),
    Triple("copilot", "Copilot", listOf("com.microsoft.copilot")),
    Triple("perplexity", "Perplexity", listOf("ai.perplexity.app.android")),
    Triple("bixby", "Bixby", listOf("com.samsung.android.bixby.agent",
        "com.samsung.android.bixby.wakeup", "com.samsung.android.app.spage")),
    Triple("claude", "Claude", listOf("com.anthropic.claude")),
    Triple("alexa", "Alexa", listOf("com.amazon.dee.app")),
    Triple("grok", "Grok", listOf("ai.x.grok")),
    Triple("deepseek", "DeepSeek", listOf("com.deepseek.chat")),
    Triple("poe", "Poe", listOf("com.quora.poe")),
    Triple("characterai", "Character.AI",
        listOf("ai.character.app"))
)

/** System default assistant package, from the secure
 *  setting Android itself maintains. */
fun defaultAssistantPackage(context: Context): String? = try {
    Settings.Secure.getString(context.contentResolver,
        "assistant")?.let {
        ComponentName.unflattenFromString(it)?.packageName }
} catch (e: Exception) { null }

/** v70 (Dávid via Barney): choice ids ("gemini") were
 *  compared against package names, so Gemini selected
 *  directly always said unavailable while System default
 *  (same Gemini) worked. Resolve id -> packages first.
 *  Pure for tests. */
fun assistantChoiceIsDefault(choice: String,
                             defaultPkg: String?): Boolean {
    if (choice == "system") return true
    if (defaultPkg == null) return false
    val pkgs = aiAssistants.firstOrNull { it.first == choice }
        ?.third ?: listOf(choice)
    if (defaultPkg in pkgs) return true
    // Gemini as default lives in the Google app on many
    // devices (no separate Bard package).
    return choice == "gemini" &&
        defaultPkg == "com.google.android.googlequicksearchbox"
}

fun aiAssistantOptions(context: Context): List<Pair<String, String>> {
    val defaultPkg = defaultAssistantPackage(context)
    val options = mutableListOf("system" to "System default assistant")
    for ((id, label, pkgs) in aiAssistants) {
        val installed = pkgs.any { pkg ->
            try { context.packageManager.getPackageInfo(pkg, 0); true }
            catch (e: Exception) { false }
        }
        // Gemini is available when it IS the default even
        // without the Bard package (Google-app hosted).
        val available = installed ||
            assistantChoiceIsDefault(id, defaultPkg)
        if (available) options += id to
            if (assistantChoiceIsDefault(id, defaultPkg))
                "$label · Default" else label
    }
    return options
}

/** v70 (Barney): the assistant list is DETECTED, not a
 *  set list — voice-interaction services, ACTION_ASSIST
 *  handlers, and known AI apps actually installed.
 *  Absent apps never appear; kind says honestly whether
 *  it can act as an assistant or just opens the app. */
data class AssistantEntry(val id: String, val label: String,
    val pkg: String, val isAssistant: Boolean,
    val isDefault: Boolean)

fun detectAssistants(context: Context): List<AssistantEntry> {
    val pm = context.packageManager
    val defaultPkg = defaultAssistantPackage(context)
    val byPkg = linkedMapOf<String, Boolean>()
    fun note(pkg: String?, assistant: Boolean) {
        if (pkg.isNullOrBlank() || pkg == context.packageName)
            return
        byPkg[pkg] = (byPkg[pkg] ?: false) || assistant
    }
    try {
        pm.queryIntentServices(
            Intent("android.service.voice.VoiceInteractionService"),
            android.content.pm.PackageManager.MATCH_ALL)
            .forEach { note(it.serviceInfo?.packageName, true) }
    } catch (e: Exception) { }
    try {
        pm.queryIntentActivities(Intent(Intent.ACTION_ASSIST),
            android.content.pm.PackageManager.MATCH_ALL)
            .forEach { note(it.activityInfo?.packageName, true) }
    } catch (e: Exception) { }
    for ((_, _, pkgs) in aiAssistants) for (pkg in pkgs) {
        val installed = try {
            pm.getPackageInfo(pkg, 0); true
        } catch (e: Exception) { false }
        if (installed) note(pkg, false)
    }
    // Gemini hosted in the Google app as default: one
    // Gemini entry, not a separate "Google" assistant.
    val geminiDefault = defaultPkg ==
        "com.google.android.googlequicksearchbox"
    if (geminiDefault) {
        byPkg.remove("com.google.android.googlequicksearchbox")
        note("com.google.android.apps.bard", true)
    }
    val entries = byPkg.map { (pkg, isAssistant) ->
        val known = aiAssistants.firstOrNull { pkg in it.third }
        val label = known?.second ?: try {
            pm.getApplicationLabel(
                pm.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) { pkg }
        AssistantEntry(
            id = known?.first ?: pkg, label = label, pkg = pkg,
            isAssistant = isAssistant ||
                assistantChoiceIsDefault(known?.first ?: pkg,
                    defaultPkg),
            isDefault = assistantChoiceIsDefault(
                known?.first ?: pkg, defaultPkg))
    }
    // De-dupe by id (Bixby ships several packages), keep
    // the default/assistant-capable representative.
    return entries.groupBy { it.id }.values.map { group ->
        group.sortedWith(compareByDescending<AssistantEntry> {
            it.isDefault }.thenByDescending { it.isAssistant })
            .first()
    }.sortedWith(compareByDescending<AssistantEntry> {
        it.isDefault }.thenBy { it.label.lowercase() })
}

@Composable
fun AiAssistantSettings(prefs: Prefs) {
    val theme = LocalDuoTheme.current
    val context = LocalContext.current
    // v70: refresh on install/uninstall (v62 inventory
    // generation watcher) — a newly installed assistant
    // appears, a deleted one vanishes.
    val entries = remember(AppCache.generation) {
        detectAssistants(context) }
    val defaultPkg = remember(AppCache.generation) {
        defaultAssistantPackage(context) }
    val defaultLabel = remember(defaultPkg) {
        defaultPkg?.let { pkg ->
            entries.firstOrNull { it.isDefault }?.label ?: try {
                context.packageManager.getApplicationLabel(
                    context.packageManager
                        .getApplicationInfo(pkg, 0)).toString()
            } catch (e: Exception) { pkg } } }
    // Selected assistant uninstalled: fall back to System
    // default gracefully, no dead entry.
    LaunchedEffect(entries) {
        if (prefs.aiAssistant != "system" &&
            entries.none { it.id == prefs.aiAssistant })
            prefs.updateAiAssistant("system")
    }
    Text(tr("AI assistant"), color = theme.onSheet,
        fontSize = 16.sp,
        modifier = Modifier.padding(bottom = 8.dp))
    @Composable
    fun Row(id: String, label: String, subtitle: String,
            pkg: String?) {
        val sel = prefs.aiAssistant == id
        Surface(shape = RoundedCornerShape(18.dp),
            color = if (sel) theme.accent.copy(alpha = .16f)
                else theme.chipBg,
            modifier = Modifier.fillMaxWidth()
                .padding(bottom = 8.dp)
                .border(if (sel) 2.dp else 1.dp,
                    if (sel) theme.accent else theme.border,
                    RoundedCornerShape(18.dp))
                .clickable {
                    if (!sel) Haptics.toggle()
                    prefs.updateAiAssistant(id) }
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .a11ySelectable(a11yJoinDescription(
                    listOf(tr(label), subtitle)), sel) {
                    if (!sel) Haptics.toggle()
                    prefs.updateAiAssistant(id) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val icon = remember(pkg) { pkg?.let {
                    try { drawableToBitmap(
                        context.packageManager
                            .getApplicationIcon(it))
                        ?.asImageBitmap() }
                    catch (e: Exception) { null } } }
                if (icon != null) Image(icon, null,
                    Modifier.size(40.dp)
                        .clip(currentIconShape()))
                else Box(Modifier.size(40.dp)
                    .clip(currentIconShape())
                    .background(theme.accent.copy(alpha = .2f)),
                    contentAlignment = Alignment.Center) {
                    DuoGlyph("ai", theme.accent, 22.dp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr(label), color = theme.onSheet,
                        fontSize = 16.sp,
                        fontWeight = if (sel) FontWeight.SemiBold
                            else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                    Text(subtitle,
                        color = theme.onSheet.copy(alpha = .65f),
                        fontSize = 13.sp, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                }
                if (sel) DuoGlyph("check", theme.accent, 20.dp)
            }
        }
    }
    Row("system", "System default assistant",
        defaultLabel?.let { tr("Currently") + " " + it }
            ?: tr("None set"), defaultPkg)
    entries.forEach { e ->
        Row(e.id, e.label,
            listOfNotNull(
                if (e.isDefault) tr("Default") else null,
                tr(if (e.isAssistant) "Assistant"
                    else "Opens the app"))
                .joinToString(" · "), e.pkg)
    }
}

/**
 * Launch the chosen AI assistant, overlay first where Android allows it.
 *
 * Honest limits: only the SYSTEM DEFAULT assistant can reliably show its
 * overlay/draw-over panel (via ACTION_ASSIST — the system routes it to the
 * default VoiceInteractionService, which shows its session UI over the
 * launcher). A launcher cannot call another app's
 * VoiceInteractionService.showSession — that API is for the service itself.
 * For a non-default choice we try ACTION_ASSIST targeted at its package
 * (works if that app exposes an assist activity), then its launch intent
 * (full app). Gemini keeps its v6 lesson: untargeted ACTION_ASSIST opened
 * the Google app, so for Gemini the targeted/full-app route comes first
 * unless Gemini IS the system default.
 */
fun openAiAssistant(context: Context, choice: String) {
    // v70: selected assistant uninstalled since choosing
    // it — fall back to the system default, never a dead
    // "isn't available" for a stale entry.
    if (choice != "system" && choice != "gemini") {
        val pkgs = aiAssistants.firstOrNull {
            it.first == choice }?.third ?: listOf(choice)
        val anyInstalled = pkgs.any { pkg -> try {
            context.packageManager.getPackageInfo(pkg, 0); true
        } catch (e: Exception) { false } }
        if (!anyInstalled) {
            openAiAssistant(context, "system"); return }
    }
    // v12 Gemini overlay fix. v11 fired a plain ACTION_ASSIST activity
    // intent; on Barnabas's Fold that resolves into the Google app itself
    // (Gemini is the default assistant but lives inside the Google app),
    // so swipe-up opened Google instead of the Gemini overlay.
    // The correct route is Activity.showAssist(), which asks Android to
    // show the default assistant's session/overlay — Gemini's floating
    // panel — without launching any app UI.
    val defaultAssistantPkg = defaultAssistantPackage(context)
    val chosenIsDefault = assistantChoiceIsDefault(
        choice, defaultAssistantPkg)

    if (chosenIsDefault) {
        val activity = context as? Activity
        if (activity != null) {
            try { if (activity.showAssist(null)) return } catch (e: Exception) { }
        }
    }
    if (choice == "system" || choice == "gemini") {
        // Gemini-specific fallbacks, in order — never the plain Google app.
        val candidates = listOf(
            Intent("com.samsung.android.intent.action.AI_ASSIST")
                .setPackage("com.google.android.googlequicksearchbox"),
            Intent(Intent.ACTION_ASSIST).setPackage("com.google.android.apps.bard"),
            context.packageManager.getLaunchIntentForPackage("com.google.android.apps.bard"),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://gemini.google.com/")))
        for (i in candidates) {
            if (i == null) continue
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { context.startActivity(i); return } catch (e: Exception) { }
        }
        Toast.makeText(context, tr("Gemini isn't available on this device"),
            Toast.LENGTH_SHORT).show()
        return
    }
    // Resolve the choice id to its real packages (v70:
    // setPackage("bixby") could never resolve).
    val pkgs = aiAssistants.firstOrNull { it.first == choice }
        ?.third ?: listOf(choice)
    val candidates = pkgs.flatMap { pkg -> listOf(
        Intent(Intent.ACTION_ASSIST).setPackage(pkg),
        context.packageManager.getLaunchIntentForPackage(pkg)) }
    for (i in candidates) {
        if (i == null) continue
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { context.startActivity(i); return } catch (e: Exception) { }
    }
    Toast.makeText(context, tr("That assistant isn't available on this device"),
        Toast.LENGTH_SHORT).show()
}

/**
 * Discover interests management (v11): auto-detected interests with
 * strength, remove/block, add custom (free text + suggestions),
 * pin/boost, hidden sources, reset. All on-device; ranking reads these
 * prefs directly, so edits apply to the feed immediately.
 */
/* v14 hidden apps: lockable list (PIN hashed + framework BiometricPrompt,
 * no extra dependency). Unlock lasts only while this screen is open;
 * leaving or pressing home relocks. */
fun biometricAvailable(context: Context): Boolean = try {
    if (android.os.Build.VERSION.SDK_INT >= 30) {
        val bm = context.getSystemService(android.hardware.biometrics.BiometricManager::class.java)
        bm?.canAuthenticate(
            android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG or
            android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL) ==
            android.hardware.biometrics.BiometricManager.BIOMETRIC_SUCCESS
    } else if (android.os.Build.VERSION.SDK_INT >= 29) {
        @Suppress("DEPRECATION")
        context.getSystemService(android.hardware.biometrics.BiometricManager::class.java)
            ?.canAuthenticate() ==
            android.hardware.biometrics.BiometricManager.BIOMETRIC_SUCCESS
    } else false
} catch (e: Exception) { false }

fun promptBiometricUnlock(context: Context, onSuccess: () -> Unit,
                          onError: (String) -> Unit) {
    try {
        val activity = context as? android.app.Activity
            ?: run { onError(tr("Biometrics unavailable here.")); return }
        val executor = androidx.core.content.ContextCompat.getMainExecutor(context)
        val prompt = android.hardware.biometrics.BiometricPrompt.Builder(activity)
            .setTitle(tr("Hidden apps"))
            .setSubtitle(tr("Unlock to view your hidden apps"))
            .apply {
                if (android.os.Build.VERSION.SDK_INT >= 30) setAllowedAuthenticators(
                    android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                else @Suppress("DEPRECATION") setDeviceCredentialAllowed(true)
            }
            .build()
        prompt.authenticate(android.os.CancellationSignal(), executor,
            object : android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(
                    result: android.hardware.biometrics.BiometricPrompt.AuthenticationResult?) {
                    onSuccess()
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    // User cancel is not an error worth shouting about.
                    // 10 = user canceled, 13 = negative button.
                    if (errorCode != 10 && errorCode != 13)
                        onError(errString?.toString() ?: tr("Biometric unlock failed."))
                }
            })
    } catch (e: Exception) { onError(tr("Biometric unlock failed.")) }
}

@Composable
fun HiddenAppsScreen(prefs: Prefs, apps: List<AppEntry>, onBack: () -> Unit) {
    // v57: system back gesture/button from the vault goes
    // through the exact same return as the ‹ button —
    // App Library first, home only on the next back.
    BackHandler { onBack() }
    val theme = LocalDuoTheme.current
    val context = LocalContext.current
    val canBiometric = remember { biometricAvailable(context) }
    var unlocked by remember {
        mutableStateOf(prefs.hiddenLockMode == "none") }
    var pinEntry by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var settingPin by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    // Relock on home gesture (screen also leaves, but belt and braces).
    LaunchedEffect(HomeResetRequest.counter) {
        if (HomeResetRequest.counter > 0) unlocked = prefs.hiddenLockMode == "none"
    }
    fun tryBiometric() = promptBiometricUnlock(context,
        onSuccess = { unlocked = true; error = null },
        onError = { error = it })
    // Biometric-first when allowed: prompt straight away on open.
    LaunchedEffect(Unit) {
        if (!unlocked && prefs.hiddenBiometric && canBiometric &&
            prefs.hiddenLockMode in listOf("pin", "biometric")) tryBiometric()
    }
    val hidden = apps.filter { appKey(it) in prefs.hiddenApps }
        .sortedBy { it.label.lowercase() }

    Column(Modifier.fillMaxSize().background(theme.sheetSolid)
        .wrapContentWidth(Alignment.CenterHorizontally)
        .widthIn(max = 760.dp).fillMaxWidth()
        .padding(horizontal = 20.dp).statusBarsPadding()
        // v15: PIN setup/unlock rides up above the keyboard.
        .imePadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = theme.onSheet, fontSize = 30.sp,
                modifier = Modifier.clickable { onBack() }.padding(end = 12.dp))
            Column {
                Text(tr("Hidden apps"), color = theme.onSheet, fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold)
                Text(if (unlocked) tr("Launch or unhide — unhiding restores the app where it was")
                     else tr("Locked"),
                    color = theme.onSheet.copy(alpha = .68f), fontSize = 12.sp)
            }
        }
        if (!unlocked) {
            Column(Modifier.fillMaxWidth().weight(1f)
                .verticalScrollWithEdgeFade()
                .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                DuoGlyph("eyeOff", theme.onSheet.copy(alpha = .8f), 44.dp)
                Spacer(Modifier.height(16.dp))
                when {
                    prefs.hiddenLockMode == "unset" && !settingPin -> {
                        Text(tr("Protect this list?"), color = theme.onSheet,
                            fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text(tr("Hidden apps stay out of the library, search, Suggested and the dock either way. A lock stops anyone holding your unlocked phone from opening this list. Recommended: set a PIN") +
                            if (canBiometric)
                                tr(" (fingerprint/face works too).")
                            else ".",
                            color = theme.onSheet.copy(alpha = .68f), fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp))
                        Button(onClick = { settingPin = true },
                            shape = RoundedCornerShape(50)) { Text(tr("Set a PIN")) }
                        if (canBiometric) TextButton(onClick = {
                            prefs.updateHiddenLockMode("biometric"); tryBiometric()
                        }) { Text(tr("Use fingerprint / face only"), color = theme.link) }
                        TextButton(onClick = {
                            prefs.updateHiddenLockMode("none"); unlocked = true
                        }) { Text(tr("No lock"), color = theme.onSheet.copy(alpha = .7f)) }
                    }
                    settingPin -> {
                        Text(tr("Choose a 4–6 digit PIN"), color = theme.onSheet,
                            fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(value = pinEntry,
                            onValueChange = { pinEntry = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text(tr("New PIN")) }, singleLine = true,
                            visualTransformation =
                                androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword),
                            modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(value = pinConfirm,
                            onValueChange = { pinConfirm = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text(tr("Confirm PIN")) }, singleLine = true,
                            visualTransformation =
                                androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword),
                            modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth())
                        error?.let { Text(tr(it), color = Color(0xFFFF9D97), fontSize = 13.sp,
                            modifier = Modifier.padding(top = 10.dp)) }
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = {
                            when {
                                pinEntry.length < 4 -> error = "PIN needs at least 4 digits."
                                pinEntry != pinConfirm -> error = "PINs do not match."
                                else -> {
                                    prefs.setHiddenPin(pinEntry)
                                    pinEntry = ""; pinConfirm = ""; error = null
                                    settingPin = false; unlocked = true
                                }
                            }
                        }, shape = RoundedCornerShape(50)) { Text(tr("Save PIN")) }
                        TextButton(onClick = { settingPin = false; error = null }) {
                            Text(tr("Cancel"), color = theme.onSheet.copy(alpha = .7f)) }
                    }
                    else -> {
                        if (prefs.hiddenLockMode == "pin") {
                            Text(tr("Enter PIN"), color = theme.onSheet, fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(14.dp))
                            OutlinedTextField(value = pinEntry,
                                onValueChange = {
                                    pinEntry = it.filter { c -> c.isDigit() }.take(6) },
                                label = { Text(tr("PIN")) }, singleLine = true,
                                visualTransformation =
                                    androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword),
                                modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth())
                            Spacer(Modifier.height(14.dp))
                            Button(onClick = {
                                val lockSecs = prefs.hiddenPinLockoutSeconds()
                                when {
                                    lockSecs > 0 -> error =
                                        tr("Too many tries — wait") + " ${lockSecs}s."
                                    prefs.verifyHiddenPin(pinEntry) -> {
                                        pinEntry = ""; error = null; unlocked = true
                                    }
                                    else -> {
                                        pinEntry = ""
                                        val wait = prefs.hiddenPinLockoutSeconds()
                                        error = if (wait > 0)
                                            tr("Too many tries — wait") + " ${wait}s."
                                        else "Wrong PIN."
                                    }
                                }
                            }, shape = RoundedCornerShape(50)) { Text(tr("Unlock")) }
                        }
                        if (prefs.hiddenBiometric && canBiometric) {
                            Spacer(Modifier.height(8.dp))
                            TextButton(onClick = { tryBiometric() }) {
                                Text(tr("Use fingerprint / face"), color = theme.link) }
                        }
                        error?.let { Text(tr(it), color = Color(0xFFFF9D97), fontSize = 13.sp,
                            modifier = Modifier.padding(top = 10.dp),
                            textAlign = TextAlign.Center) }
                    }
                }
            }
        } else {
            val hiddenListState =
                androidx.compose.foundation.lazy.rememberLazyListState()
            LazyColumn(state = hiddenListState,
                modifier = Modifier.weight(1f)
                    .verticalScrollEdgeFade(hiddenListState),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 28.dp)) {
                item {
                    // First-run tip: how hiding works, where to find it.
                    Surface(shape = RoundedCornerShape(18.dp), color = theme.chipBg,
                        modifier = Modifier.fillMaxWidth()
                            .border(1.dp, theme.border, RoundedCornerShape(18.dp))) {
                        Text(tr("How to hide an app: long-press it anywhere ") +
                            tr("(home page, dock, App Library or search) and choose \u201cHide app…\u201d. It disappears from the Library, search, Suggested, the dock and your home pages — it is not uninstalled, and unhiding here puts it back where it was. You can also reach this list from the page editor (long-press empty space \u2192 Hidden apps)."),
                            color = theme.onSheet.copy(alpha = .8f), fontSize = 13.sp,
                            modifier = Modifier.padding(14.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (hidden.isEmpty()) item {
                    Text(tr("Nothing hidden yet."), color = theme.onSheet.copy(alpha = .68f),
                        fontSize = 14.sp, modifier = Modifier.padding(vertical = 16.dp))
                }
                items(hidden, key = { appKey(it) }) { app ->
                    Row(verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(theme.chipBg)
                            .padding(horizontal = 14.dp, vertical = 10.dp)) {
                        val hiddenIcon = app.displayIcon(
                            LocalIconScope.current, "library")
                        if (hiddenIcon != null) Image(hiddenIcon, app.label,
                            Modifier.size(42.dp)
                                .clip(currentIconShape()))
                        else Text(app.label.take(1), color = theme.onSheet,
                            fontSize = 20.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(42.dp), textAlign = TextAlign.Center)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(app.label, color = theme.onSheet, fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold, maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                            Text(tr(app.category), color = theme.onSheet.copy(alpha = .6f),
                                fontSize = 12.sp)
                        }
                        TextButton(onClick = { launchApp(context, app) }) {
                            Text(tr("Open"), color = theme.link) }
                        TextButton(onClick = { prefs.unhideApp(app) }) {
                            Text(tr("Unhide"), color = theme.onSheet) }
                    }
                }
                item {
                    Spacer(Modifier.height(14.dp))
                    SettingsCard("lock", "Lock") {
                        Text(when (prefs.hiddenLockMode) {
                            "pin" -> tr("PIN lock on") +
                                if (prefs.hiddenBiometric && canBiometric)
                                    tr(", fingerprint/face also allowed.") else "."
                            "biometric" -> tr("Fingerprint/face lock on.")
                            "none" -> tr("No lock — anyone with your unlocked phone can open this list.")
                            else -> tr("No lock set yet.")
                        }, color = theme.onSheet.copy(alpha = .68f), fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 10.dp)
                                .horizontalScrollWithEdgeFade()) {
                            DuoChip(if (prefs.hasHiddenPin) "Change PIN" else "Set PIN",
                                false) { unlocked = false; settingPin = true }
                            if (canBiometric) DuoChip("Fingerprint / face only",
                                prefs.hiddenLockMode == "biometric") {
                                prefs.clearHiddenPin()
                                prefs.updateHiddenLockMode("biometric")
                                prefs.updateHiddenBiometric(true)
                            }
                            DuoChip("No lock", prefs.hiddenLockMode == "none") {
                                prefs.clearHiddenPin()
                                prefs.updateHiddenLockMode("none")
                            }
                        }
                        SettingSwitch("Fingerprint / face unlock",
                            "Allow biometrics alongside the PIN.",
                            prefs.hiddenBiometric) { prefs.updateHiddenBiometric(it) }
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun InterestsScreen(prefs: Prefs, onBack: () -> Unit) {
    val theme = LocalDuoTheme.current
    var customText by remember { mutableStateOf("") }
    var confirmReset by remember { mutableStateOf(false) }
    val learned = prefs.topicAffinity.entries.sortedByDescending { it.value }
    val explicit = prefs.explicitInterests.entries.sortedByDescending { it.value }
    val maxStrength = (learned.maxOfOrNull { it.value } ?: 1).coerceAtLeast(1)

    Column(Modifier.fillMaxSize().background(theme.sheetSolid)
        .wrapContentWidth(Alignment.CenterHorizontally)
        .widthIn(max = 760.dp).fillMaxWidth()
        .padding(horizontal = 20.dp).statusBarsPadding()
        // v15: PIN setup/unlock rides up above the keyboard.
        .imePadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = theme.onSheet, fontSize = 30.sp,
                modifier = Modifier.clickable { onBack() }.padding(end = 12.dp))
            Column {
                Text(tr("Discover interests"), color = theme.onSheet, fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold)
                Text(tr("Personalisation on-device · feeds fetch from their services"),
                    color = theme.onSheet.copy(alpha = .68f), fontSize = 12.sp)
            }
        }
        val interestsListState =
            androidx.compose.foundation.lazy.rememberLazyListState()
        LazyColumn(state = interestsListState,
            modifier = Modifier.weight(1f)
                .verticalScrollEdgeFade(interestsListState),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 28.dp)) {

            item {
                SettingsCard("plus", "Add an interest") {
                    Text(tr("Type anything — a topic, team, place or hobby. Headlines matching it rank higher in your feed."),
                        color = theme.onSheet.copy(alpha = .68f), fontSize = 12.sp)
                    Text(tr("Suggestions"), color = theme.onSheet.copy(alpha = .75f),
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (topic in interestTopics) {
                            val weight = prefs.explicitInterests[topic] ?: 0
                            Surface(shape = RoundedCornerShape(50),
                                color = if (weight > 0) theme.chipSelectedBg else theme.chipBg,
                                modifier = Modifier.clickable {
                                    prefs.setExplicitInterest(topic, if (weight > 0) 0 else 2)
                                }) {
                                Text((if (weight > 0) "✓ " else "") + tr(topic),
                                    color = if (weight > 0) theme.chipSelectedFg else theme.onSheet,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                        }
                    }
                }
            }

            item {
                SettingsCard("star", "Your interests") {
                    if (explicit.isEmpty()) Text(
                        tr("None added yet. Added, boosted and pinned interests show here; blocked topics show here too so you can unblock them."),
                        color = theme.onSheet.copy(alpha = .68f), fontSize = 13.sp)
                    for ((topic, weight) in explicit) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(tr(topic), color = theme.onSheet, fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold)
                                Text(tr(when {
                                    weight >= 3 -> "Pinned — always boosted"
                                    weight == 2 -> "Boosted"
                                    weight == 1 -> "Added"
                                    else -> "Blocked — hidden from feed"
                                }), color = theme.onSheet.copy(alpha = .65f), fontSize = 12.sp)
                            }
                            if (weight > 0) {
                                TextButton(onClick = {
                                    prefs.setExplicitInterest(topic, if (weight >= 3) 2 else 3)
                                }) { Text(if (weight >= 3) tr("Unpin") else tr("Pin"),
                                    color = theme.onSheet, fontSize = 13.sp) }
                                TextButton(onClick = { prefs.setExplicitInterest(topic, 0) }) {
                                    Text(tr("Remove"), color = theme.onSheet, fontSize = 13.sp) }
                            } else {
                                TextButton(onClick = { prefs.setExplicitInterest(topic, 0) }) {
                                    Text(tr("Unblock"), color = theme.onSheet, fontSize = 13.sp) }
                            }
                        }
                    }
                }
            }

            item {
                SettingsCard("news", "Learn from outside the launcher") {
                    Text(tr("Honest limits first: Android's sandbox means Boo(k) cannot see your searches or what you read inside other apps — no browser history, no screen reading, ever. These toggles (on by default, turn any off here or in the setup wizard) use only what Android legitimately offers, on-device, and every learned interest below shows where it came from and can be removed."),
                        color = theme.onSheet.copy(alpha = .68f), fontSize = 12.sp)
                    SettingSwitch("Learn from app usage",
                        tr("Apps you use a lot suggest topics (heavy BBC Sport use -> Sport). Needs Usage Access; on by default."),
                        prefs.learnFromUsage) { prefs.updateLearnFromUsage(it) }
                    SettingSwitch("Learn from notification titles",
                        tr("Topic keywords from notification titles + app name only. Message bodies are never read; messaging, mail and social apps are excluded. On by default."),
                        prefs.learnFromNotifications) {
                        prefs.updateLearnFromNotifications(it) }
                    SettingSwitch("Learn from Boo(k) searches",
                        tr("Topics from searches you type into Boo(k) Search and App Library search. On-device only; the query itself is not stored, only matched topics. On by default."),
                        prefs.learnFromSearch) {
                        prefs.updateLearnFromSearch(it) }
                    SettingSwitch("Learn from installed apps",
                        tr("Apps you chose to install suggest topics (a cycling app -> Cycling). App names only, on-device. On by default."),
                        prefs.learnFromInstalled) {
                        prefs.updateLearnFromInstalled(it) }
                    SettingSwitch("Learn from calendar titles",
                        tr("Topic keywords from your upcoming event titles (\u201cFootball training\u201d -> Sport). Needs calendar access; event details never leave the phone. On by default."),
                        prefs.learnFromCalendar) {
                        prefs.updateLearnFromCalendar(it) }
                    SettingSwitch("Learn from coarse location",
                        tr("Your town/area name becomes a local topic (local news + Entertainment). Needs coarse location; coordinates are never stored. On by default."),
                        prefs.learnFromLocation) {
                        prefs.updateLearnFromLocation(it) }
                    Text(tr("Always on, in-launcher only: what you open, how long you read (dwell), the News/Entertainment mix you choose, and time-of-day app habits for the dock and suggestions. Reset everything in Discover interests."),
                        color = theme.onSheet.copy(alpha = .68f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 6.dp))
                    Text(tr("Tip: share any article or link to \u201cTeach Boo(k) an interest\u201d from another app's share menu to teach it directly."),
                        color = theme.onSheet.copy(alpha = .68f), fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp))
                    if (prefs.outsideInterests.isEmpty()) Text(
                        tr("Nothing learned from outside yet."),
                        color = theme.onSheet.copy(alpha = .68f), fontSize = 13.sp,
                        modifier = Modifier.padding(top = 10.dp))
                    for ((topic, source) in prefs.outsideInterests.entries
                        .sortedBy { it.key }) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(tr(topic), color = theme.onSheet, fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold)
                                Text(tr("Source") + ": " + tr(source),
                                    color = theme.onSheet.copy(alpha = .65f),
                                    fontSize = 12.sp)
                            }
                            TextButton(onClick = {
                                prefs.setExplicitInterest(topic, 2)
                                prefs.removeOutsideInterest(topic)
                            }) { Text(tr("Boost"), color = theme.onSheet, fontSize = 13.sp) }
                            TextButton(onClick = {
                                prefs.removeOutsideInterest(topic)
                            }) { Text(tr("Remove"), color = theme.onSheet, fontSize = 13.sp) }
                        }
                    }
                }
            }

            item {
                SettingsCard("ai", "Auto-detected from your reading") {
                    Text(tr("Learned from articles you open and how long you read them. Remove one and it is blocked so it stops coming back; boost one to see more of it."),
                        color = theme.onSheet.copy(alpha = .68f), fontSize = 12.sp)
                    if (learned.isEmpty()) Text(
                        tr("Nothing learned yet — tap a few stories in the feed and interests will appear here with their strength."),
                        color = theme.onSheet.copy(alpha = .68f), fontSize = 13.sp,
                        modifier = Modifier.padding(top = 8.dp))
                    for ((topic, strength) in learned) {
                        Column(Modifier.padding(vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(tr(topic), color = theme.onSheet, fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f))
                                Text(tr("strength") + " $strength",
                                    color = theme.onSheet.copy(alpha = .65f), fontSize = 12.sp)
                                TextButton(onClick = {
                                    prefs.setExplicitInterest(topic, 2)
                                }) { Text(tr("Boost"), color = theme.onSheet, fontSize = 13.sp) }
                                TextButton(onClick = { prefs.removeLearnedInterest(topic) }) {
                                    Text(tr("Remove"), color = theme.onSheet, fontSize = 13.sp) }
                            }
                            // Strength bar
                            Box(Modifier.fillMaxWidth().height(5.dp)
                                .clip(RoundedCornerShape(50)).background(theme.chipBg)) {
                                Box(Modifier.fillMaxWidth(
                                    (strength.toFloat() / maxStrength).coerceIn(.05f, 1f))
                                    .fillMaxHeight().clip(RoundedCornerShape(50))
                                    .background(theme.accent))
                            }
                        }
                    }
                    if (prefs.sourceAffinity.isNotEmpty()) {
                        Text(tr("Sources you read most"),
                            color = theme.onSheet.copy(alpha = .75f), fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
                        for ((id, count) in prefs.sourceAffinity.entries
                            .sortedByDescending { it.value }.take(6)) {
                            Text(newsSourceById(id).label +
                                " · $count " + tr("opens"),
                                color = theme.onSheet.copy(alpha = .8f), fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 2.dp))
                        }
                    }
                }
            }

            if (prefs.hiddenNewsSources.isNotEmpty()) item {
                SettingsCard("close", "Hidden sources") {
                    for (id in prefs.hiddenNewsSources) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(newsSourceById(id).label, color = theme.onSheet,
                                fontSize = 15.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = { prefs.unhideNewsSource(id) }) {
                                Text(tr("Unhide"), color = theme.onSheet, fontSize = 13.sp) }
                        }
                    }
                }
            }

            item {
                SettingsCard("refresh", "Reset") {
                    Text(tr("Clears learned interests, added/pinned/blocked topics and hidden sources. The feed goes back to freshest-first from your chosen sources. Your source choices stay."),
                        color = theme.onSheet.copy(alpha = .68f), fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { confirmReset = true },
                        shape = RoundedCornerShape(50)) { Text(tr("Reset personalisation")) }
                    Text(tr("Privacy: personalisation is calculated and stored only on this phone. No account, no tracking, nothing is uploaded — the only network traffic is fetching the RSS feeds you chose."),
                        color = theme.onSheet.copy(alpha = .68f), fontSize = 12.sp,
                        modifier = Modifier.padding(top = 10.dp))
                }
            }
        }
        // v13 design rule: the add/search field sits at the bottom.
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = customText,
                onValueChange = { customText = it },
                placeholder = { Text(tr("Add an interest — e.g. Poole, burgers")) },
                singleLine = true, shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                if (customText.isNotBlank()) {
                    prefs.setExplicitInterest(customText, 2); customText = ""
                }
            }, shape = RoundedCornerShape(50)) { Text(tr("Add")) }
        }
    }

    if (confirmReset) AlertDialog(onDismissRequest = { confirmReset = false },
        containerColor = theme.sheetSolid, titleContentColor = theme.onSheet,
        textContentColor = theme.onSheet, shape = RoundedCornerShape(28.dp),
        title = { Text(tr("Reset personalisation?"), fontWeight = FontWeight.SemiBold) },
        text = { Text(tr("Learned interests, your added/pinned/blocked topics and hidden sources will be cleared. This only affects this phone.")) },
        confirmButton = {
            TextButton(onClick = { prefs.resetPersonalisation(); confirmReset = false }) {
                Text(tr("Reset"), color = theme.onSheet) }
        },
        dismissButton = {
            TextButton(onClick = { confirmReset = false }) {
                Text(tr("Keep"), color = theme.onSheet) }
        })
}

/* ------------------------------------------------------------------ */
/* v11 wallpaper chooser helpers.                                      */
/* ------------------------------------------------------------------ */

/** Bundled gradient wallpapers: id -> (label, top colour, bottom colour). */
val bundledWallpapers: List<Triple<String, String, Pair<Long, Long>>> = listOf(
    Triple("duo-night", "Boo(k) Night", 0xFF141826L to 0xFF05070DL),
    Triple("duo-blue", "Boo(k) Blue", 0xFF1D4ED8L to 0xFF0B1226L),
    Triple("sunset", "Sunset", 0xFFF97316L to 0xFF7C2D12L),
    Triple("forest", "Forest", 0xFF166534L to 0xFF052E16L),
    Triple("plum", "Plum", 0xFF7E22CEL to 0xFF2E1065L),
    Triple("slate", "Slate", 0xFF475569L to 0xFF0F172AL),
    Triple("sand", "Sand", 0xFFFDE68AL to 0xFFD97706L),
    Triple("mono", "Mono Black", 0xFF111111L to 0xFF000000L)
)

fun applyWallpaperBitmap(context: Context, bitmap: android.graphics.Bitmap,
                         target: String): Boolean = try {
    val wm = android.app.WallpaperManager.getInstance(context)
    val flags = if (target == "home_lock")
        android.app.WallpaperManager.FLAG_SYSTEM or android.app.WallpaperManager.FLAG_LOCK
    else android.app.WallpaperManager.FLAG_SYSTEM
    wm.setBitmap(bitmap, null, true, flags)
    true
} catch (e: Exception) { false }

/** Centre-crop to the screen aspect (crop guidance: the middle of the
 *  image is what shows — keep the subject centred), then set. */
fun applyWallpaperFromUri(context: Context, uri: Uri, target: String): Boolean = try {
    val metrics = context.resources.displayMetrics
    val targetRatio = metrics.widthPixels.toFloat() / metrics.heightPixels.toFloat()
    val original = context.contentResolver.openInputStream(uri)?.use {
        android.graphics.BitmapFactory.decodeStream(it)
    } ?: return false
    val ratio = original.width.toFloat() / original.height.toFloat()
    val cropped = if (ratio > targetRatio) {
        val w = (original.height * targetRatio).toInt()
        android.graphics.Bitmap.createBitmap(original, (original.width - w) / 2, 0, w, original.height)
    } else {
        val h = (original.width / targetRatio).toInt()
        android.graphics.Bitmap.createBitmap(original, 0, (original.height - h) / 2, original.width, h)
    }
    applyWallpaperBitmap(context, cropped, target)
} catch (e: Exception) { false }

fun applyBundledWallpaper(context: Context, id: String, target: String): Boolean {
    val (_, _, colours) = bundledWallpapers.firstOrNull { it.first == id } ?: return false
    val metrics = context.resources.displayMetrics
    val w = metrics.widthPixels.coerceAtLeast(720)
    val h = metrics.heightPixels.coerceAtLeast(1280)
    val bitmap = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val paint = android.graphics.Paint()
    paint.shader = android.graphics.LinearGradient(0f, 0f, 0f, h.toFloat(),
        colours.first.toInt(), colours.second.toInt(), android.graphics.Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
    return applyWallpaperBitmap(context, bitmap, target)
}
