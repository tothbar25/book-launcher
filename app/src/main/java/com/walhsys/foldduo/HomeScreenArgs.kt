package com.walhsys.foldduo

import android.appwidget.AppWidgetHost

// v38.1: HomeScreen took 23 parameters (30 dex registers
// before the body even started) as part of a 306-register
// method ART rejected with VerifyError. One args holder;
// unused island/home-role params dropped.
class HomeScreenArgs(
    val prefs: Prefs, val apps: List<AppEntry>,
    val dock: List<AppEntry>, val recents: List<AppEntry>,
    val inner: Boolean, val landscape: Boolean,
    val sideDock: Boolean, val dockPosition: String,
    val pinnedDock: List<AppEntry>,
    val suggestedDockKeys: Set<String>,
    val widgetHost: AppWidgetHost,
    val onSearch: () -> Unit,
    val onGoogleSearch: () -> Unit,
    val onLongPressApp: (AppEntry) -> Unit,
    val onUserPageChanged: (Int) -> Unit,
    val onCustomiseDock: () -> Unit,
    val onNewsSettings: () -> Unit,
    val onPageEditChanged: (Boolean) -> Unit,
    val searchOverlayOpen: Boolean,
    val onHiddenApps: () -> Unit,
    val onSettings: (String?) -> Unit,
)
