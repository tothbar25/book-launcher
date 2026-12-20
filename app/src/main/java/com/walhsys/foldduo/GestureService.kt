package com.walhsys.foldduo
import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
class GestureAccessibilityService : AccessibilityService() {
    private var imePackage: String? = null
    private var imeCheckedAtMs: Long = 0L
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // v123: foreground package only (window-state
        // events were already subscribed for gestures;
        // no window content is read, canRetrieveWindow-
        // Content stays false, no screenshot). The
        // taskbar trigger uses it to match its handle
        // lightness to the app underneath. System UI,
        // our own windows and the keyboard never count
        // as the foreground app.
        if (event?.eventType !=
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)
            return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "android" ||
            pkg == "com.android.systemui") return
        // v124: DEFAULT_INPUT_METHOD was read from
        // Settings on every window-state event.
        val nowMs = System.currentTimeMillis()
        if (nowMs - imeCheckedAtMs > 60_000L) {
            imeCheckedAtMs = nowMs
            imePackage = try {
                Settings.Secure.getString(contentResolver,
                    Settings.Secure.DEFAULT_INPUT_METHOD)
                    ?.substringBefore('/') }
            catch (e: Exception) { null }
        }
        val ime = imePackage
        if (pkg == ime) return
        if (foregroundPackage != pkg)
            foregroundPackage = pkg
    }
    override fun onInterrupt() {}
    override fun onServiceConnected() { instance = this }
    override fun onDestroy() { if (instance === this) instance = null; super.onDestroy() }
    companion object {
        @Volatile var instance: GestureAccessibilityService? = null
        /** v123: last foreground app package from
         *  window-state events, or null if the
         *  accessibility service is not enabled. */
        var foregroundPackage by mutableStateOf<String?>(null)
        fun expandNotifications(): Boolean = instance?.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS) ?: false
        fun expandQuickSettings(): Boolean = instance?.performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS) ?: false
        fun lockScreen(): Boolean = instance?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) ?: false

        /**
         * True if the user has enabled the service in system settings, even if
         * this process hasn't bound to it yet. Used to decide whether a swipe
         * should show the enable prompt (v4) instead of silently failing.
         */
        fun isEnabledInSettings(context: Context): Boolean {
            if (instance != null) return true
            return try {
                val enabled = Settings.Secure.getString(
                    context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
                val me = ComponentName(context, GestureAccessibilityService::class.java).flattenToString()
                enabled.split(':').any { it.equals(me, ignoreCase = true) }
            } catch (e: Exception) { false }
        }
    }
}
