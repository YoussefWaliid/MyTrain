package com.example.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.repository.AppUpdateUiState
import com.example.model.AppLanguage
import com.example.model.LocationUiState
import com.example.model.TripSearchResult
import com.example.notifications.TrainAlarmScheduler
import com.example.ui.components.AlarmLeadTimeDialog
import com.example.ui.components.AppUpdateBanner
import com.example.ui.components.DelayReportDialog
import com.example.ui.components.LocationRationaleBottomSheet
import com.example.ui.components.TrainTimelineBottomSheet
import com.example.ui.components.UnknownSourcesPermissionDialog
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.state.MainViewModel
import com.example.ui.theme.QitariTheme
import com.example.utils.ShareUtils
import com.example.utils.TimeUtils
import java.io.File

private enum class QitariTab(
    val route: String,
    val labelAr: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    SEARCH("search", "البحث", "Search", Icons.Filled.Search, Icons.Outlined.Search),
    HOME("home", "الرئيسية", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    MAP("map", "الخريطة", "Map", Icons.Filled.Map, Icons.Outlined.Map),
    FAVORITES("favorites", "المفضلة", "Saved", Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder),
    SETTINGS("settings", "الإعدادات", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QitariApp(viewModel: MainViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val timetable by viewModel.timetable.collectAsStateWithLifecycle()
    val locationState by viewModel.locationState.collectAsStateWithLifecycle()
    val nearestStation by viewModel.nearestStation.collectAsStateWithLifecycle()
    val criteria by viewModel.searchCriteria.collectAsStateWithLifecycle()
    val unifiedStations by viewModel.unifiedStations.collectAsStateWithLifecycle()
    val isMultimodalRoute by viewModel.isMultimodalRoute.collectAsStateWithLifecycle()
    val searchResultsPair by viewModel.searchResults.collectAsStateWithLifecycle()
    val multimodalJourneys by viewModel.multimodalJourneys.collectAsStateWithLifecycle()
    val filteredStations by viewModel.filteredStations.collectAsStateWithLifecycle()
    val stationBoard by viewModel.selectedStationBoard.collectAsStateWithLifecycle()
    val homeNextTrains by viewModel.homeNextTrains.collectAsStateWithLifecycle()
    val estimatedTrains by viewModel.estimatedMapTrains.collectAsStateWithLifecycle()
    val liveTrip by viewModel.liveTripState.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val frequentTrips by viewModel.frequentTrips.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val activeAlarms by viewModel.activeAlarms.collectAsStateWithLifecycle()
    val selectedTimelineTrip by viewModel.selectedTripForTimeline.collectAsStateWithLifecycle()
    val updateState by viewModel.timetableUpdateState.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val nowMinutes by viewModel.nowMinutes.collectAsStateWithLifecycle()
    val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()
    val requestedMapTab by viewModel.requestedMapTab.collectAsStateWithLifecycle()

    val isArabic = prefs.language == AppLanguage.AR
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showForegroundRationale by remember { mutableStateOf(false) }
    var showBackgroundRationale by remember { mutableStateOf(false) }
    var alarmDialogTrip by remember { mutableStateOf<TripSearchResult?>(null) }
    var delayDialogTrip by remember { mutableStateOf<TripSearchResult?>(null) }
    var pendingTrackTrip by remember { mutableStateOf<TripSearchResult?>(null) }
    var pendingInstallFile by remember { mutableStateOf<Pair<File, String?>?>(null) }
    var showUnknownSourcesDialog by remember { mutableStateOf(false) }

    val isOffline = remember(context, nowMinutes) { checkDeviceOffline(context) }

    val fgLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
    }

    val bgLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setBackgroundArrivalAlert(granted)
        pendingTrackTrip?.let { trip ->
            viewModel.startLiveTripTracking(context, trip, withArrivalAlert = true)
            pendingTrackTrip = null
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    fun launchApkInstaller(apkFile: File, htmlUrl: String?) {
        if (viewModel.canRequestPackageInstalls()) {
            context.startActivity(viewModel.buildInstallApkIntent(apkFile))
        } else {
            pendingInstallFile = apkFile to htmlUrl
            showUnknownSourcesDialog = true
        }
    }

    val unknownSourcesSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val pending = pendingInstallFile
        if (pending != null && viewModel.canRequestPackageInstalls()) {
            pendingInstallFile = null
            context.startActivity(viewModel.buildInstallApkIntent(pending.first))
        }
    }

    // Automatically open Android APK installer screen as soon as download completes
    LaunchedEffect(appUpdateState) {
        val ready = appUpdateState as? AppUpdateUiState.ReadyToInstall ?: return@LaunchedEffect
        launchApkInstaller(ready.apkFile, ready.info.htmlUrl)
    }

    LaunchedEffect(Unit) {
        if (viewModel.hasForegroundLocationPermission()) {
            viewModel.onLocationPermissionResult(true)
        } else if (!prefs.locationRationaleDismissed) {
            showForegroundRationale = true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(uiMessage) {
        uiMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUiMessage()
        }
    }

    fun requestForegroundLocationFlow() {
        when {
            !viewModel.hasForegroundLocationPermission() -> showForegroundRationale = true
            !viewModel.hasFineLocationPermission() -> {
                // Prompt for Precise location upgrade or open App Settings if needed
                fgLocationLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
            else -> viewModel.refreshLocation()
        }
    }

    fun openAppLocationPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        )
        context.startActivity(intent)
    }

    fun startTrackingWithPermissions(trip: TripSearchResult) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (!viewModel.hasForegroundLocationPermission()) {
            pendingTrackTrip = trip
            showForegroundRationale = true
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            prefs.backgroundArrivalAlertEnabled &&
            !viewModel.hasBackgroundLocationPermission()
        ) {
            pendingTrackTrip = trip
            showBackgroundRationale = true
            return
        }
        viewModel.startLiveTripTracking(context, trip, withArrivalAlert = true)
    }

    QitariTheme(
        themeMode = prefs.themeMode,
        language = prefs.language,
        textSizeScale = prefs.textSizeScale
    ) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: QitariTab.SEARCH.route

        fun navigateToTab(tab: QitariTab) {
            navController.navigate(tab.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        TopAppBar(
                            windowInsets = WindowInsets.statusBars,
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                titleContentColor = MaterialTheme.colorScheme.onBackground
                            ),
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "قطاري" else "Qitari",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val timeStr = remember(nowMinutes, isArabic) {
                                        TimeUtils.formatTo12Hour(TimeUtils.currentTime24String(), isArabic)
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(20.dp)
                                    ) {
                                        Text(
                                            text = timeStr,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            },
                            actions = {
                                val locPillText = when {
                                    nearestStation != null -> nearestStation!!.station.localizedName(isArabic)
                                    locationState is LocationUiState.Loading -> if (isArabic) "تحديد..." else "Locating..."
                                    else -> if (isArabic) "تحديد موقعي" else "Locate"
                                }
                                Surface(
                                    color = if (nearestStation != null) {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable {
                                            if (locationState is LocationUiState.Available &&
                                                (locationState as LocationUiState.Available).isApproximateOnly
                                            ) {
                                                openAppLocationPermissionSettings()
                                            } else {
                                                requestForegroundLocationFlow()
                                            }
                                        }
                                        .testTag("topbar_location_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (locationState is LocationUiState.Loading && nearestStation == null) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(13.dp),
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (nearestStation != null) Icons.Filled.LocationOn else Icons.Filled.MyLocation,
                                                contentDescription = if (isArabic) "تحديث الموقع" else "Refresh location",
                                                tint = if (nearestStation != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Text(
                                            text = locPillText,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = if (nearestStation != null) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                if (appUpdateState is AppUpdateUiState.Available) {
                                    IconButton(
                                        onClick = { navigateToTab(QitariTab.SETTINGS) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SystemUpdate,
                                            contentDescription = if (isArabic) "تحديث متاح" else "Update available",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        )
                        AppUpdateBanner(
                            updateState = appUpdateState,
                            isArabic = isArabic,
                            onDownloadClick = { viewModel.downloadAppUpdate(it) },
                            onInstallClick = { ready -> launchApkInstaller(ready.apkFile, ready.info.htmlUrl) },
                            onDismiss = { viewModel.dismissUpdateBanner() }
                        )
                    }
                },
                bottomBar = {
                    if (!useNavRail) {
                        Column {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                QitariTab.entries.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = if (isArabic) tab.labelAr else tab.labelEn
                                            )
                                        },
                                        label = { Text(if (isArabic) tab.labelAr else tab.labelEn) },
                                        modifier = Modifier.testTag("nav_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            QitariTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = if (isArabic) tab.labelAr else tab.labelEn
                                        )
                                    },
                                    label = { Text(if (isArabic) tab.labelAr else tab.labelEn) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val contentModifier = if (currentRoute == QitariTab.MAP.route) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier.widthIn(max = 720.dp).fillMaxSize()
                        }

                        NavHost(
                            navController = navController,
                            startDestination = QitariTab.SEARCH.route,
                            modifier = contentModifier
                        ) {
                            composable(QitariTab.SEARCH.route) {
                                val isFav = favorites.any {
                                    it.startStationId == criteria.startStationId &&
                                        it.endStationId == criteria.endStationId
                                }
                                SearchScreen(
                                    isArabic = isArabic,
                                    stations = timetable.stations,
                                    unifiedStations = unifiedStations,
                                    filteredStations = filteredStations,
                                    criteria = criteria,
                                    isMultimodalRoute = isMultimodalRoute,
                                    searchResults = searchResultsPair.first,
                                    multimodalJourneys = multimodalJourneys,
                                    showPastFallbackBanner = searchResultsPair.second,
                                    stationBoardItems = stationBoard,
                                    frequentTrips = frequentTrips,
                                    activeAlarms = activeAlarms,
                                    isFavoriteRoute = isFav,
                                    trackedTrainId = liveTrip?.trip?.trainId,
                                    nowMinutes = nowMinutes,
                                    nearestStation = nearestStation,
                                    onSelectStart = { viewModel.setStartStation(it) },
                                    onSelectEnd = { viewModel.setEndStation(it) },
                                    onSwapStations = { viewModel.swapStations() },
                                    onToggleFavorite = {
                                        viewModel.toggleFavoriteRoute(criteria.startStationId, criteria.endStationId)
                                    },
                                    onUpcomingOnlyChange = { viewModel.setUpcomingOnly(it) },
                                    onPeriodFilterChange = { viewModel.setPeriodFilter(it) },
                                    onSpeedFilterChange = { viewModel.setSpeedFilter(it) },
                                    onCustomDepartureMinutesChange = { viewModel.setCustomDepartureMinutes(it) },
                                    onStationQueryChange = { viewModel.setStationSearchQuery(it) },
                                    onSelectStationBoard = { viewModel.selectStationBoard(it) },
                                    onApplyQuickRoute = { s, e -> viewModel.applyQuickRoute(s, e) },
                                    onOpenTimeline = { viewModel.openTimelineForTrip(it) },
                                    onOpenAlarmDialog = { alarmDialogTrip = it },
                                    onShareTrip = { ShareUtils.shareTrip(context, it, isArabic) },
                                    onShareMultimodalJourney = { ShareUtils.shareMultimodalJourney(context, it, isArabic) },
                                    onOpenDelayDialog = { delayDialogTrip = it },
                                    onTrackTrip = { startTrackingWithPermissions(it) },
                                    onOpenOfficialMetroMap = {
                                        viewModel.requestOpenMetroMap()
                                        navigateToTab(QitariTab.MAP)
                                    }
                                )
                            }

                            composable(QitariTab.HOME.route) {
                                val railSafeStartId = criteria.startStationId.takeUnless { it.startsWith("m_") }
                                    ?: "abu_zaabal_balad"
                                val fallbackStation = timetable.stations.firstOrNull {
                                    it.id == railSafeStartId
                                } ?: timetable.stations.firstOrNull()

                                HomeScreen(
                                    isArabic = isArabic,
                                    isOffline = isOffline,
                                    isRefreshing = criteria.isRefreshing,
                                    locationState = locationState,
                                    nearestStation = nearestStation,
                                    fallbackStation = fallbackStation,
                                    nextTrains = homeNextTrains,
                                    liveTrip = liveTrip,
                                    onRefresh = { viewModel.refreshAll() },
                                    onRequestLocationPermission = { requestForegroundLocationFlow() },
                                    onOpenGpsSettings = {
                                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                    },
                                    onSetAsDeparture = { stId ->
                                        viewModel.setStartStation(stId)
                                        viewModel.showMessage(
                                            if (isArabic) "تم تعيين محطة القيام وتحديث الرحلات" else "Departure station set"
                                        )
                                        navigateToTab(QitariTab.SEARCH)
                                    },
                                    onNextTrainFromMyLocation = {
                                        val stId = nearestStation?.station?.id ?: railSafeStartId
                                        viewModel.setStartStation(stId)
                                        navigateToTab(QitariTab.SEARCH)
                                    },
                                    onPickStationManually = { navigateToTab(QitariTab.SEARCH) },
                                    onStopLiveTrip = { viewModel.stopLiveTripTracking(context) },
                                    onSelectBoardTrain = { item ->
                                        val stId = nearestStation?.station?.id ?: railSafeStartId
                                        viewModel.applyQuickRoute(stId, item.destination.id)
                                        navigateToTab(QitariTab.SEARCH)
                                    }
                                )
                            }

                            composable(QitariTab.MAP.route) {
                                MapScreen(
                                    isArabic = isArabic,
                                    isOffline = isOffline,
                                    stations = timetable.stations,
                                    estimatedTrains = estimatedTrains,
                                    locationState = locationState,
                                    requestedMapTab = requestedMapTab,
                                    onConsumeRequestedMapTab = { viewModel.consumeRequestedMapTab() },
                                    onSetDeparture = { stId ->
                                        viewModel.setStartStation(stId)
                                        navigateToTab(QitariTab.SEARCH)
                                    },
                                    onRefreshLocation = { requestForegroundLocationFlow() }
                                )
                            }

                            composable(QitariTab.FAVORITES.route) {
                                FavoritesScreen(
                                    isArabic = isArabic,
                                    stations = timetable.stations,
                                    favorites = favorites,
                                    frequentTrips = frequentTrips,
                                    recentHistory = recentHistory,
                                    activeAlarms = activeAlarms,
                                    onOpenRoute = { s, e ->
                                        viewModel.applyQuickRoute(s, e)
                                        navigateToTab(QitariTab.SEARCH)
                                    },
                                    onRemoveFavorite = { s, e -> viewModel.toggleFavoriteRoute(s, e) },
                                    onCancelAlarm = { tId, sId -> viewModel.cancelTrainAlarm(tId, sId) },
                                    onClearHistory = { viewModel.clearHistory() },
                                    onGoToSearch = { navigateToTab(QitariTab.SEARCH) }
                                )
                            }

                            composable(QitariTab.SETTINGS.route) {
                                SettingsScreen(
                                    preferences = prefs,
                                    timetable = timetable,
                                    updateState = updateState,
                                    appUpdateState = appUpdateState,
                                    onLanguageChange = { viewModel.setLanguage(it) },
                                    onThemeModeChange = { viewModel.setThemeMode(it) },
                                    onTextSizeChange = { viewModel.setTextSizeScale(it) },
                                    onAutoSelectNearestChange = { viewModel.setAutoSelectNearest(it) },
                                    onDefaultLeadMinutesChange = { viewModel.setDefaultLeadMinutes(it) },
                                    onArrivalMinutesBeforeChange = { viewModel.setArrivalMinutesBefore(it) },
                                    onToggleBackgroundArrivalAlert = { enable ->
                                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                                            !viewModel.hasBackgroundLocationPermission()
                                        ) {
                                            if (!viewModel.hasForegroundLocationPermission()) {
                                                showForegroundRationale = true
                                            } else {
                                                showBackgroundRationale = true
                                            }
                                        } else {
                                            viewModel.setBackgroundArrivalAlert(enable)
                                        }
                                    },
                                    onRequestExactAlarmPermission = {
                                        TrainAlarmScheduler.buildExactAlarmSettingsIntent(context)?.let {
                                            context.startActivity(it)
                                        }
                                    },
                                    onImportJson = { viewModel.importTimetableJson(it) },
                                    onFetchRemoteJson = { viewModel.fetchTimetableFromUrl(it) },
                                    onResetBundledJson = { viewModel.resetTimetableToBundled() },
                                    onCheckAppUpdates = { repo -> viewModel.checkAppUpdates(repo, silent = false) },
                                    onDownloadAppUpdate = { info -> viewModel.downloadAppUpdate(info) },
                                    onInstallReadyUpdate = { ready -> launchApkInstaller(ready.apkFile, ready.info.htmlUrl) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showUnknownSourcesDialog) {
            UnknownSourcesPermissionDialog(
                isArabic = isArabic,
                releaseHtmlUrl = pendingInstallFile?.second,
                onOpenInstallPermissionSettings = {
                    showUnknownSourcesDialog = false
                    viewModel.buildUnknownSourcesSettingsIntent()?.let {
                        unknownSourcesSettingsLauncher.launch(it)
                    }
                },
                onDismiss = { showUnknownSourcesDialog = false }
            )
        }

        // Foreground Location Rationale Sheet
        if (showForegroundRationale) {
            LocationRationaleBottomSheet(
                isArabic = isArabic,
                isBackgroundPrompt = false,
                onAllowClick = {
                    showForegroundRationale = false
                    viewModel.dismissLocationRationale()
                    fgLocationLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                },
                onManualFallbackClick = {
                    showForegroundRationale = false
                    viewModel.dismissLocationRationale()
                    pendingTrackTrip?.let {
                        viewModel.startLiveTripTracking(context, it, withArrivalAlert = false)
                        pendingTrackTrip = null
                    }
                }
            )
        }

        // Separate Background Location Rationale Sheet
        if (showBackgroundRationale) {
            LocationRationaleBottomSheet(
                isArabic = isArabic,
                isBackgroundPrompt = true,
                onAllowClick = {
                    showBackgroundRationale = false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        bgLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                    }
                },
                onManualFallbackClick = {
                    showBackgroundRationale = false
                    viewModel.setBackgroundArrivalAlert(false)
                    pendingTrackTrip?.let {
                        viewModel.startLiveTripTracking(context, it, withArrivalAlert = true)
                        pendingTrackTrip = null
                    }
                }
            )
        }

        // Train Timeline Bottom Sheet
        selectedTimelineTrip?.let { trip ->
            TrainTimelineBottomSheet(
                trip = trip,
                isArabic = isArabic,
                nowMinutes = nowMinutes,
                onDismiss = { viewModel.closeTimelineSheet() },
                onStartLiveTracking = {
                    viewModel.closeTimelineSheet()
                    startTrackingWithPermissions(trip)
                },
                onShareWhatsApp = { ShareUtils.shareTrip(context, trip, isArabic, preferWhatsApp = true) },
                onSetAlarm = { alarmDialogTrip = trip },
                onReportDelay = { delayDialogTrip = trip }
            )
        }

        // Alarm Lead-Time Dialog
        alarmDialogTrip?.let { trip ->
            AlarmLeadTimeDialog(
                trainId = trip.trainId,
                departureTime24 = trip.depTime,
                defaultLeadMinutes = prefs.defaultLeadMinutes,
                isArabic = isArabic,
                onConfirm = { leadMin ->
                    viewModel.scheduleTrainAlarm(
                        trainId = trip.trainId,
                        stationId = trip.startStation.id,
                        stationName = trip.startStation.localizedName(isArabic),
                        destinationId = trip.endStation.id,
                        departureTime24 = trip.depTime,
                        leadMinutes = leadMin
                    )
                    alarmDialogTrip = null
                },
                onDismiss = { alarmDialogTrip = null }
            )
        }

        // Delay Report Dialog
        delayDialogTrip?.let { trip ->
            DelayReportDialog(
                trainId = trip.trainId,
                isArabic = isArabic,
                onSubmit = { tag, delayMin, note ->
                    viewModel.submitDelayReport(
                        trainId = trip.trainId,
                        stationId = trip.startStation.id,
                        statusTag = tag,
                        delayMinutes = delayMin,
                        note = note
                    )
                    delayDialogTrip = null
                },
                onDismiss = { delayDialogTrip = null }
            )
        }
    }
}

private fun checkDeviceOffline(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val network = cm.activeNetwork ?: return true
    val caps = cm.getNetworkCapabilities(network) ?: return true
    return !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
