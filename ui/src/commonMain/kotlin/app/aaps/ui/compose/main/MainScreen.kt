package app.aaps.ui.compose.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aaps.core.interfaces.navigation.ElementType
import app.aaps.core.interfaces.notifications.AapsNotification
import app.aaps.core.interfaces.plugin.PluginBase
import app.aaps.core.interfaces.pump.BolusProgressState
import app.aaps.core.ui.CoreUiStrings
import app.aaps.core.ui.compose.AapsTheme
import app.aaps.core.ui.compose.LocalDateUtil
import app.aaps.core.ui.compose.LocalSnackbarHostState
import app.aaps.core.ui.compose.dialogs.OkCancelDialog
import app.aaps.core.ui.compose.dialogs.ThreeButtonDialog
import app.aaps.core.ui.compose.glass.GlassAmbientStatusBarBand
import app.aaps.core.ui.compose.navigation.NavigationRequest
import app.aaps.core.ui.compose.preference.PreferenceSubScreenDef
import app.aaps.core.ui.compose.pump.PumpActivityDialog
import app.aaps.core.ui.compose.pump.PumpActivityFab
import app.aaps.core.ui.compose.stringResource
import app.aaps.ui.UiStrings
import app.aaps.ui.compose.aboutDialog.AboutAlertDialog
import app.aaps.ui.compose.aboutDialog.AboutDialogData
import app.aaps.ui.compose.dashboard.aimibrasil.AimiBrActiveStyleNameState
import app.aaps.ui.compose.dashboard.aimibrasil.AimiBrActiveZoneGlowState
import app.aaps.ui.compose.dashboard.aimibrasil.AimiBrImmersiveState
import app.aaps.ui.compose.dashboard.aimibrasil.AimiBrTopBarShownState
import app.aaps.ui.compose.maintenance.ImportSource
import app.aaps.ui.compose.maintenance.MaintenanceDialogs
import app.aaps.ui.compose.maintenance.MaintenanceViewModel
import app.aaps.ui.compose.manageSheet.ManageSheetState
import app.aaps.ui.compose.manageSheet.ManageViewModel
import app.aaps.ui.compose.overview.EatReminderBanner
import app.aaps.ui.compose.overview.OverviewScreen
import app.aaps.ui.compose.overview.chips.ChipsViewModel
import app.aaps.ui.compose.overview.graphs.GraphViewModel
import app.aaps.ui.compose.overview.statusLights.StatusViewModel
import app.aaps.ui.compose.quickLaunch.QuickLaunchAction
import app.aaps.ui.compose.quickLaunch.QuickLaunchToolbar
import app.aaps.ui.compose.quickLaunch.ResolvedQuickLaunchItem
import app.aaps.ui.compose.scenes.ActiveSceneBanner
import app.aaps.ui.compose.scenesSheet.ScenesBottomSheet
import app.aaps.ui.compose.scenesSheet.ScenesViewModel
import app.aaps.ui.compose.treatmentsSheet.TreatmentBottomSheet
import app.aaps.ui.compose.treatmentsSheet.TreatmentViewModel
import app.aaps.ui.search.SearchIndexEntry
import app.aaps.ui.search.SearchResults
import app.aaps.ui.search.SearchUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    mainViewModel: MainViewModel,
    uiState: MainUiState,
    aboutDialogData: AboutDialogData?,
    manageSheetState: ManageSheetState,
    manageViewModel: ManageViewModel,
    maintenanceViewModel: MaintenanceViewModel,
    statusViewModel: StatusViewModel,
    treatmentViewModel: TreatmentViewModel,
    scenesViewModel: ScenesViewModel,
    loopActionViewModel: app.aaps.ui.compose.loopSheet.LoopActionViewModel,
    // Search
    searchUiState: SearchUiState,
    onSearchQueryChange: (String) -> Unit,
    onSearchClear: () -> Unit,
    onSearchActiveChange: (Boolean) -> Unit,
    onSearchResultClick: (SearchIndexEntry) -> Unit,
    onSearchHistoryClick: (String) -> Unit,
    onSearchHistoryRemove: (String) -> Unit,
    onSearchPluginToggle: (PluginBase) -> Unit,
    onConfirmSearchPluginSwitch: () -> Unit,
    onDismissSearchPluginSwitch: () -> Unit,
    onConfirmSearchHardwarePump: () -> Unit,
    onDismissSearchHardwarePump: () -> Unit,
    // Menu/navigation
    onMenuClick: () -> Unit,
    onNavigate: (NavigationRequest) -> Unit,
    onDrawerClosed: () -> Unit,
    onAboutDialogDismiss: () -> Unit,
    /** Null hides the button - only Android has the problem it links to. */
    onOpenBatteryHelp: (() -> Unit)?,
    onMaintenanceSheetDismiss: () -> Unit,
    onDirectoryClick: () -> Unit,
    onLaunchBrowser: (String) -> Unit,
    onBringToForeground: () -> Unit,
    onImportSettingsNavigate: (ImportSource) -> Unit,
    onRecreateActivity: () -> Unit,
    // Notifications
    notifications: List<AapsNotification>,
    onDismissNotification: (AapsNotification) -> Unit,
    onNotificationActionClick: (AapsNotification) -> Unit,
    autoShowNotificationSheet: Boolean,
    onAutoShowConsumed: () -> Unit,
    // Pump setup
    pumpSetupPlugin: PluginBase? = null,
    // BG source shortcut
    bgSetupPlugin: PluginBase? = null,
    bgQualityBadgeIcon: ImageVector? = null,
    bgQualityBadgeTint: Color = Color.Unspecified,
    bgQualityBadgeDescription: String? = null,
    // Objectives progress
    objectivesSetupPlugin: PluginBase? = null,
    objectivesProgressText: String? = null,
    objectivesProgressDescription: String? = null,
    // Permissions
    permissionsMissing: Boolean = false,
    onPermissionsClick: () -> Unit = {},
    // Toolbar
    quickLaunchItems: List<ResolvedQuickLaunchItem> = emptyList(),
    onQuickLaunchActionClick: (QuickLaunchAction) -> Unit = {},
    calcProgress: Int,
    graphViewModel: GraphViewModel,
    chipsViewModel: ChipsViewModel,
    statusLightsDef: PreferenceSubScreenDef,
    treatmentButtonsDef: PreferenceSubScreenDef,
    // Pump activity
    bolusState: BolusProgressState? = null,
    pumpStatusText: String = "",
    queueStatusText: AnnotatedString? = null,
    isPumpCommunicating: Boolean = false,
    onStopBolus: () -> Unit = {},
    /** Replaces only the home content; drawer, toolbar, notifications and shell chrome remain. */
    dashboardV2Content: (@Composable (commandsAllowed: Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
    /** True for the GLASS and ESSENTIAL skins: shows [GlassNavigationBar] (with the profile) instead of
     *  [MainNavigationBar] and hides the Quick Launch toolbar. The other skins keep [MainNavigationBar]. */
    useGlassChrome: Boolean = false,
    isAimiBrasil: Boolean = false,
) {
    LocalDateUtil.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showTreatmentSheet by remember { mutableStateOf(false) }
    var showAutomationSheet by remember { mutableStateOf(false) }
    var showLoopActionSheet by remember { mutableStateOf(false) }
    val automationState by scenesViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = LocalSnackbarHostState.current

    LaunchedEffect(uiState.isDrawerOpen) {
        if (uiState.isDrawerOpen) {
            drawerState.open()
        } else {
            drawerState.close()
        }
    }

    LaunchedEffect(drawerState.isClosed) {
        if (drawerState.isClosed && uiState.isDrawerOpen) {
            onDrawerClosed()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            MainDrawer(
                drawerState = drawerState,
                versionName = mainViewModel.versionName,
                onNavigate = { request ->
                    scope.launch {
                        drawerState.close()
                        onDrawerClosed()
                        onNavigate(request)
                    }
                },
                isTreatmentsEnabled = uiState.isProfileLoaded,
                showExit = mainViewModel.showExit
            )
        },
        gesturesEnabled = drawerState.isOpen,
        modifier = modifier
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val previewMode = maxHeight < PREVIEW_MODE_MIN_HEIGHT
            var chromeVisible by remember { mutableStateOf(false) }
            val showChrome = !previewMode || chromeVisible
            val accessibilityManager = LocalAccessibilityManager.current
            var topBarHeightPx by remember { mutableIntStateOf(0) }
            var bottomBarHeightPx by remember { mutableIntStateOf(0) }
            val aimiBrImmersive by AimiBrImmersiveState
            val aimiBrZoneGlow by AimiBrActiveZoneGlowState
            val aimiBrStyleName by AimiBrActiveStyleNameState
            var overviewStacked by remember { mutableStateOf(false) }
            var topBarHidden by remember { mutableStateOf(false) }
            var topBarPeekDone by rememberSaveable { mutableStateOf(false) }
            val searchActive by rememberUpdatedState(searchUiState.isSearchActive)
            val inPreviewMode by rememberUpdatedState(previewMode)
            LaunchedEffect(Unit) {
                if (topBarPeekDone) return@LaunchedEffect
                delay(TOP_BAR_PEEK_MS)
                if (!searchActive) topBarHidden = true
                topBarPeekDone = true
            }
            val topBarScrollConnection = remember {
                object : NestedScrollConnection {
                    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                        if (searchActive) return Offset.Zero
                        val userInput = source == NestedScrollSource.UserInput
                        val pushUp = consumed.y < -TOP_BAR_SCROLL_THRESHOLD_PX || (userInput && available.y < -TOP_BAR_SCROLL_THRESHOLD_PX)
                        val pullDown = userInput && available.y > TOP_BAR_SCROLL_THRESHOLD_PX
                        if (inPreviewMode) {
                            if (pushUp) chromeVisible = false else if (pullDown) chromeVisible = true
                        } else {
                            if (pushUp) topBarHidden = true else if (pullDown) topBarHidden = false
                        }
                        return Offset.Zero
                    }
                }
            }
            val externalTopBarShown by AimiBrTopBarShownState
            val topBarShown = if (aimiBrImmersive && !searchUiState.isSearchActive) false
            else if (isAimiBrasil && !searchUiState.isSearchActive) externalTopBarShown
            else if (previewMode) showChrome
            else showChrome && !(topBarHidden && !searchUiState.isSearchActive)
            val drawerOpen = drawerState.isOpen
            LaunchedEffect(chromeVisible, previewMode, drawerOpen, searchUiState.isSearchActive) {
                if (!previewMode) {
                    chromeVisible = false
                    return@LaunchedEffect
                }
                if (chromeVisible && !drawerOpen && !searchUiState.isSearchActive) {
                    delay(accessibilityManager?.calculateRecommendedTimeoutMillis(AUTO_HIDE_DELAY_MS, containsIcons = true, containsControls = true) ?: AUTO_HIDE_DELAY_MS)
                    chromeVisible = false
                }
            }
            Scaffold { scaffoldPadding ->
                val hasToolbar = quickLaunchItems.isNotEmpty() && (!useGlassChrome || isAimiBrasil)
                val topBarSpace by animateDpAsState(
                    targetValue = if (topBarShown) with(density) { topBarHeightPx.toDp() } else 0.dp,
                    label = "topBarSpace"
                )
                val contentPadding = if (previewMode || aimiBrImmersive) PaddingValues(0.dp)
                else if (isAimiBrasil) {
                    PaddingValues(
                        top = if (topBarShown) scaffoldPadding.calculateTopPadding() + topBarSpace else 0.dp,
                        bottom = scaffoldPadding.calculateBottomPadding()
                    )
                } else {
                    val bottomBarHeight = with(density) { bottomBarHeightPx.toDp() }
                    PaddingValues(
                        top = scaffoldPadding.calculateTopPadding() + topBarSpace,
                        bottom = scaffoldPadding.calculateBottomPadding() + bottomBarHeight
                    )
                }
                val activeSceneState by mainViewModel.activeSceneState.collectAsStateWithLifecycle()
                val sceneExpired by mainViewModel.sceneExpired.collectAsStateWithLifecycle()
                val activeSceneChainTargetName by mainViewModel.activeSceneChainTargetName.collectAsStateWithLifecycle()
                val eatReminderState by mainViewModel.eatReminderState.collectAsStateWithLifecycle()
                val masterReachable by mainViewModel.masterReachable.collectAsStateWithLifecycle()
                val masterOrPairedClient by mainViewModel.masterOrPairedClient.collectAsStateWithLifecycle()
                val showControls = stringResource(UiStrings.a11y_show_controls)
                val restoreChromeOnTap = if (previewMode && !chromeVisible) {
                    Modifier.pointerInput(previewMode, chromeVisible) {
                        detectTapGestures(onTap = { chromeVisible = true })
                    }
                } else Modifier
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(topBarScrollConnection)
                        .then(restoreChromeOnTap)
                        .semantics {
                            if (previewMode && !chromeVisible) {
                                customActions = listOf(CustomAccessibilityAction(showControls) { chromeVisible = true; true })
                            }
                        }
                ) {
                    if (dashboardV2Content != null) {
                        DashboardHomeContent(contentPadding = contentPadding) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (sceneExpired) {
                                    ActiveSceneBanner(
                                        activeState = activeSceneState,
                                        expired = true,
                                        chainTargetName = activeSceneChainTargetName,
                                        onEndClick = { mainViewModel.requestSceneDeactivation() },
                                        onDismiss = { mainViewModel.dismissExpiredScene() },
                                        endEnabled = masterReachable,
                                        formatDuration = mainViewModel::formatDuration
                                    )
                                }
                                EatReminderBanner(
                                    state = eatReminderState,
                                    onStop = mainViewModel::stopEatReminder,
                                    onExtend = mainViewModel::extendEatReminder,
                                    controlsEnabled = masterReachable
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    dashboardV2Content(masterOrPairedClient)
                                }
                            }
                        }
                    } else {
                        OverviewScreen(
                            profileName = uiState.profileName,
                            profilePsId = uiState.profilePsId,
                            isProfileModified = uiState.isProfileModified,
                            profileProgress = uiState.profileProgress,
                            tempTargetText = uiState.tempTargetText,
                            tempTargetState = uiState.tempTargetState,
                            tempTargetProgress = uiState.tempTargetProgress,
                            tempTargetReason = uiState.tempTargetReason,
                            tempTargetRecordId = uiState.tempTargetRecordId,
                            runningMode = uiState.runningMode,
                            runningModeText = uiState.runningModeText,
                            runningModeRemaining = uiState.runningModeRemaining,
                            runningModeRecordId = uiState.runningModeRecordId,
                            tbrState = uiState.tbrState,
                            tbrText = uiState.tbrText,
                            tbrProgress = uiState.tbrProgress,
                            smbState = uiState.smbState,
                            isSimpleMode = uiState.isSimpleMode,
                            calcProgress = calcProgress,
                            graphViewModel = graphViewModel,
                            chipsViewModel = chipsViewModel,
                            manageViewModel = manageViewModel,
                            statusViewModel = statusViewModel,
                            statusLightsDef = statusLightsDef,
                            onNavigate = onNavigate,
                            onTbrChipClick = mainViewModel::showTbrInfo,
                            onIobChipClick = chipsViewModel::showIobInfo,
                            notifications = notifications,
                            onDismissNotification = onDismissNotification,
                            onNotificationActionClick = onNotificationActionClick,
                            autoShowNotificationSheet = autoShowNotificationSheet,
                            onAutoShowConsumed = onAutoShowConsumed,
                            activeSceneState = activeSceneState,
                            sceneExpired = sceneExpired,
                            activeSceneChainTargetName = activeSceneChainTargetName,
                            onEndScene = { mainViewModel.requestSceneDeactivation() },
                            onDismissScene = { mainViewModel.dismissExpiredScene() },
                            endSceneEnabled = masterReachable,
                            commandsAllowed = masterOrPairedClient,
                            formatDuration = mainViewModel::formatDuration,
                            eatReminderBanner = {
                                EatReminderBanner(
                                    state = eatReminderState,
                                    onStop = mainViewModel::stopEatReminder,
                                    onExtend = mainViewModel::extendEatReminder,
                                    controlsEnabled = masterReachable
                                )
                            },
                            paddingValues = contentPadding,
                            fabBottomOffset = if (hasToolbar && showChrome) 56.dp else 0.dp,
                            overlaidBarsHeight = if (previewMode) with(density) { bottomBarHeightPx.toDp() } else 0.dp,
                            bolusState = bolusState,
                            pumpStatusText = pumpStatusText,
                            queueStatusText = queueStatusText,
                            isPumpCommunicating = isPumpCommunicating,
                            onStopBolus = onStopBolus,
                            onStackedLayout = { overviewStacked = it },
                            onCompactMenuClick = if (!topBarShown) {
                                {
                                    scope.launch {
                                        drawerState.open()
                                        if (inPreviewMode) chromeVisible = true else topBarHidden = false
                                        onMenuClick()
                                    }
                                }
                            } else null
                        )
                    }
                    if (searchUiState.isSearchActive) {
                        SearchResults(
                            results = searchUiState.results,
                            wikiResults = searchUiState.wikiResults,
                            isSearching = searchUiState.isSearching,
                            isSearchingWiki = searchUiState.isSearchingWiki,
                            wikiOffline = searchUiState.wikiOffline,
                            revision = searchUiState.revision,
                            onResultClick = onSearchResultClick,
                            onPluginToggle = onSearchPluginToggle,
                            query = searchUiState.query,
                            history = searchUiState.history,
                            onHistoryClick = onSearchHistoryClick,
                            onHistoryRemove = onSearchHistoryRemove,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(contentPadding)
                        )
                    }
                    searchUiState.pluginSwitchConfirmation?.let { confirmation ->
                        OkCancelDialog(
                            title = stringResource(CoreUiStrings.configbuilder_switch_confirmation_title),
                            message = stringResource(
                                CoreUiStrings.configbuilder_switch_confirmation,
                                confirmation.fromName,
                                confirmation.toName
                            ),
                            onConfirm = onConfirmSearchPluginSwitch,
                            onDismiss = onDismissSearchPluginSwitch
                        )
                    }
                    searchUiState.hardwarePumpConfirmation?.let { confirmation ->
                        OkCancelDialog(
                            title = stringResource(CoreUiStrings.confirmation),
                            message = confirmation.message,
                            onConfirm = onConfirmSearchHardwarePump,
                            onDismiss = onDismissSearchHardwarePump
                        )
                    }
                    if (!overviewStacked && !aimiBrImmersive && !isAimiBrasil) {
                        VersionOverlay(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(contentPadding)
                                .offset(y = if (topBarShown) -VERSION_LABEL_LIFT else 0.dp)
                        )
                    }
                    val glass = AapsTheme.glass
                    if (aimiBrImmersive || (isAimiBrasil && !topBarShown)) {
                    } else if (glass != null) {
                        GlassAmbientStatusBarBand(tokens = glass)
                    } else {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .windowInsetsTopHeight(WindowInsets.statusBars)
                                .background(MaterialTheme.colorScheme.surface)
                        )
                    }
                    if (!useGlassChrome && glass == null && !aimiBrImmersive && !isAimiBrasil) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .windowInsetsBottomHeight(WindowInsets.navigationBars)
                                .background(MaterialTheme.colorScheme.surface)
                        )
                    }
                    AnimatedVisibility(
                        visible = topBarShown,
                        enter = slideInVertically { -it },
                        exit = slideOutVertically { -it },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = scaffoldPadding.calculateTopPadding())
                            .clipToBounds()
                    ) {
                        MainTopBar(
                            searchUiState = searchUiState,
                            onMenuClick = {
                                scope.launch {
                                    drawerState.open()
                                    onMenuClick()
                                }
                            },
                            onUserManualClick = { onNavigate(NavigationRequest.UserManual) },
                            onPreferencesClick = { onNavigate(NavigationRequest.Element(ElementType.SETTINGS)) },
                            onSearchQueryChange = onSearchQueryChange,
                            onSearchClear = onSearchClear,
                            onSearchActiveChange = onSearchActiveChange,
                            isSimpleMode = uiState.isSimpleMode,
                            modifier = Modifier.onSizeChanged {
                                if (it.height > 0 && it.height != topBarHeightPx) topBarHeightPx = it.height
                            }
                        )
                    }
                    AnimatedVisibility(
                        visible = showChrome && !isAimiBrasil,
                        enter = slideInVertically { it },
                        exit = slideOutVertically { it },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = scaffoldPadding.calculateBottomPadding())
                    ) {
                        val loopActionState = loopActionViewModel.uiState.collectAsStateWithLifecycle().value
                        if (useGlassChrome) {
                            GlassNavigationBar(
                                masterOrPairedClient = masterOrPairedClient,
                                onTreatmentClick = {
                                    treatmentViewModel.refreshState()
                                    showTreatmentSheet = true
                                },
                                onScenariosClick = {
                                    scenesViewModel.refreshState()
                                    showAutomationSheet = true
                                },
                                onManagementClick = { manageSheetState.show() },
                                onNavigate = onNavigate,
                                loopActionAvailable = loopActionState.actionAvailable,
                                onLoopActionClick = { showLoopActionSheet = true },
                                modifier = Modifier.onSizeChanged {
                                    if (it.height > 0 && it.height != bottomBarHeightPx) bottomBarHeightPx = it.height
                                }
                            )
                        } else MainNavigationBar(
                            onManageClick = { manageSheetState.show() },
                            onTreatmentClick = {
                                treatmentViewModel.refreshState()
                                showTreatmentSheet = true
                            },
                            masterOrPairedClient = masterOrPairedClient,
                            onAutomationClick = {
                                scenesViewModel.refreshState()
                                showAutomationSheet = true
                            },
                            automationTotal = automationState.items.size + automationState.sceneItems.size,
                            pumpSetupPlugin = pumpSetupPlugin,
                            bgSetupPlugin = bgSetupPlugin,
                            bgQualityBadgeIcon = bgQualityBadgeIcon,
                            bgQualityBadgeTint = bgQualityBadgeTint,
                            bgQualityBadgeDescription = bgQualityBadgeDescription,
                            objectivesSetupPlugin = objectivesSetupPlugin,
                            objectivesProgressText = objectivesProgressText,
                            objectivesProgressDescription = objectivesProgressDescription,
                            onNavigate = onNavigate,
                            permissionsMissing = permissionsMissing,
                            onPermissionsClick = onPermissionsClick,
                            loopActionAvailable = loopActionState.actionAvailable,
                            onLoopActionClick = { showLoopActionSheet = true },
                            modifier = Modifier.onSizeChanged {
                                if (it.height > 0 && it.height != bottomBarHeightPx) bottomBarHeightPx = it.height
                            }
                        )
                    }
                    AnimatedVisibility(
                        visible = hasToolbar && showChrome && (isAimiBrasil || !aimiBrImmersive),
                        enter = slideInVertically { it },
                        exit = slideOutVertically { it },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                bottom = if (isAimiBrasil) scaffoldPadding.calculateBottomPadding() + 2.dp
                                else scaffoldPadding.calculateBottomPadding() + with(density) { bottomBarHeightPx.toDp() } + 8.dp
                            )
                    ) {
                        QuickLaunchToolbar(
                            items = quickLaunchItems,
                            onActionClick = onQuickLaunchActionClick,
                        )
                    }
                    if (isAimiBrasil && !topBarShown && !searchUiState.isSearchActive) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(
                                    top = scaffoldPadding.calculateTopPadding() + 10.dp,
                                    start = 12.dp,
                                    end = 12.dp
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        drawerState.open()
                                        onMenuClick()
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = "Menu",
                                    tint = Color.White.copy(alpha = 0.88f)
                                )
                            }
                            IconButton(
                                onClick = { onNavigate(NavigationRequest.Element(ElementType.SETTINGS)) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Settings",
                                    tint = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                    if (dashboardV2Content != null) {
                        val showDashboardPumpFab = isPumpCommunicating || (bolusState != null && bolusState.isSMB)
                        var dashboardPumpDialog by remember { mutableStateOf(false) }
                        LaunchedEffect(showDashboardPumpFab) {
                            if (!showDashboardPumpFab) dashboardPumpDialog = false
                        }
                        PumpActivityFab(
                            visible = showDashboardPumpFab && showChrome,
                            bolusState = bolusState,
                            onClick = { dashboardPumpDialog = true },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(contentPadding)
                                .padding(end = 16.dp, bottom = if (isAimiBrasil) 64.dp else 16.dp)
                        )
                        if (dashboardPumpDialog) {
                            PumpActivityDialog(
                                bolusState = bolusState,
                                pumpStatus = pumpStatusText,
                                queueStatus = queueStatusText,
                                isModal = false,
                                onStop = onStopBolus,
                                onDismiss = { dashboardPumpDialog = false }
                            )
                        }
                    }
                }
            }
        }
    }
    if (showTreatmentSheet) {
        val treatmentState by treatmentViewModel.uiState.collectAsStateWithLifecycle()
        TreatmentBottomSheet(
            onDismiss = { showTreatmentSheet = false },
            showCgm = treatmentState.showCgm,
            showCalibration = treatmentState.showCalibration,
            showTreatment = treatmentState.showTreatment,
            showInsulin = treatmentState.showInsulin,
            showCarbs = treatmentState.showCarbs,
            showCalculator = treatmentState.showCalculator,
            isDexcomSource = treatmentState.isDexcomSource,
            showSettingsIcon = treatmentState.showSettingsIcon,
            quickWizardItems = treatmentState.quickWizardItems,
            onNavigate = onNavigate,
            treatmentButtonsDef = treatmentButtonsDef,
        )
    }
    if (showAutomationSheet) {
        ScenesBottomSheet(
            onDismiss = { showAutomationSheet = false },
            automationItems = automationState.items,
            onItemClick = { item -> mainViewModel.requestAutomationConfirmation(item.eventId) },
            sceneItems = automationState.sceneItems,
            onSceneClick = { sceneId -> mainViewModel.requestSceneConfirmation(sceneId) },
            onEditScenesClick = { onNavigate(NavigationRequest.Element(ElementType.SCENE_MANAGEMENT)) }
        )
    }
    if (showLoopActionSheet) {
        val loopState by loopActionViewModel.uiState.collectAsStateWithLifecycle()
        app.aaps.ui.compose.loopSheet.LoopActionBottomSheet(
            state = loopState,
            onPerform = { mainViewModel.performLoopAccept() },
            onDismiss = { showLoopActionSheet = false }
        )
    }
    val actionConfirmation by mainViewModel.actionConfirmation.collectAsStateWithLifecycle()
    actionConfirmation?.let { confirmation ->
        val secondaryAction = confirmation.secondaryAction
        val secondaryLabel = confirmation.secondaryLabel
        if (secondaryAction != null && secondaryLabel != null) {
            ThreeButtonDialog(
                title = confirmation.title,
                message = confirmation.message,
                icon = confirmation.icon,
                primaryLabel = confirmation.confirmLabel ?: stringResource(CoreUiStrings.ok),
                onPrimary = { mainViewModel.executeConfirmableAction(confirmation.onConfirmAction) },
                secondaryLabel = secondaryLabel,
                onSecondary = { mainViewModel.executeConfirmableAction(secondaryAction) },
                onDismiss = { mainViewModel.dismissActionConfirmation() }
            )
        } else {
            OkCancelDialog(
                title = confirmation.title,
                message = confirmation.message,
                icon = confirmation.icon,
                onConfirm = { mainViewModel.executeConfirmableAction(confirmation.onConfirmAction) },
                onDismiss = { mainViewModel.dismissActionConfirmation() }
            )
        }
    }
    MaintenanceDialogs(
        maintenanceViewModel = maintenanceViewModel,
        showMaintenanceSheet = uiState.showMaintenanceSheet,
        onMaintenanceSheetDismiss = onMaintenanceSheetDismiss,
        onDirectoryClick = onDirectoryClick,
        onImportSettingsNavigate = onImportSettingsNavigate,
        onRecreateActivity = onRecreateActivity,
        onLaunchBrowser = onLaunchBrowser,
        onBringToForeground = onBringToForeground,
        onSnackbar = { snackbarHostState.showSnackbar(it) }
    )
    if (uiState.showAboutDialog && aboutDialogData != null) {
        AboutAlertDialog(
            data = aboutDialogData,
            onDismiss = onAboutDialogDismiss,
            onOpenBatteryHelp = onOpenBatteryHelp
        )
    }
}
private val PREVIEW_MODE_MIN_HEIGHT: Dp = 500.dp
private const val AUTO_HIDE_DELAY_MS = 3000L
private const val TOP_BAR_PEEK_MS = 1500L
private const val TOP_BAR_SCROLL_THRESHOLD_PX = 4f
private val VERSION_LABEL_LIFT: Dp = 6.dp