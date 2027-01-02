package com.lookie.oenhance.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.lookie.oenhance.contract.AccentColor
import com.lookie.oenhance.contract.AppLanguageMode
import com.lookie.oenhance.contract.AppSelection
import com.lookie.oenhance.contract.AppSelectionKey
import com.lookie.oenhance.contract.AppSelectionMode
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.DashboardSnapshot
import com.lookie.oenhance.contract.DataActivityIndicatorTarget
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.FeatureDestination
import com.lookie.oenhance.contract.HideCarrierSurface
import com.lookie.oenhance.contract.HideDesktopTextTarget
import com.lookie.oenhance.contract.HideNotificationTarget
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.LsposedScope
import com.lookie.oenhance.contract.RemoveCountdownTarget
import com.lookie.oenhance.contract.SYSTEM_FRAMEWORK_SCOPE
import com.lookie.oenhance.contract.ScopeRestartContract
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.contract.ThemeMode
import com.lookie.oenhance.contract.XiaobuFontWeightMode
import com.lookie.oenhance.contract.appSelectionKey
import com.lookie.oenhance.contract.feature
import com.lookie.oenhance.contract.titleKey
import com.lookie.oenhance.domain.FeatureMutationResult
import com.lookie.oenhance.domain.ModuleScopeSnapshot
import com.lookie.oenhance.domain.UpdateCheckResult
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.rememberToolbarSearchState
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.LocalPanelMaterialBlur
import io.github.suqi8.coui.kmp.effect.LocalPopupMaterialBlur
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.nav.core.NavController
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

internal data class AppRootParameters(
    val state: DashboardSnapshot,
    val statusBarVisibleIconSlots: StateFlow<Set<String>>,
    val moduleActive: Boolean?,
    val loadingText: String?,
    val updateCheckInProgress: Boolean,
    val updateCheckResult: UpdateCheckResult?,
    val snackbarState: AppSnackbarState,
    val supportedExternalDestinations: Set<FeatureDestination>,
    val onOpenExternalDestination: (FeatureDestination) -> Unit,
    val onFeatureEnabledChange: (EnhancementFeature, Boolean) -> FeatureMutationResult,
    val onHideCarrierSurfacesChange: (Set<HideCarrierSurface>) -> Unit,
    val onHideDataActivityIndicatorTargetsChange:
        (Set<DataActivityIndicatorTarget>) -> Unit,
    val onHideDesktopTextTargetsChange: (Set<HideDesktopTextTarget>) -> Unit,
    val onHideNotificationTargetsChange: (Set<HideNotificationTarget>) -> Unit,
    val onRemoveCountdownTargetsChange: (Set<RemoveCountdownTarget>) -> Unit,
    val onNetworkSpeedIntervalChange: (Int) -> Unit,
    val onFluidCloudAutoHideSecondsChange: (Int) -> Unit,
    val onNotificationCenterDateFormatChange: (String) -> Unit,
    val onStatusBarIconOrderChange: (List<String>, Set<String>) -> Unit,
    val onStatusBarIconOnlyVisibleChange: (Boolean) -> Unit,
    val onStatusBarIconHiddenChange: (String, Boolean) -> Unit,
    val onCorePatchOptionChange: (CorePatchOption, Boolean) -> FeatureMutationResult,
    val onXiaobuSmartCornersChange: (Boolean) -> FeatureMutationResult,
    val onXiaobuCustomStyleChange: (Boolean) -> FeatureMutationResult,
    val onXiaobuStyleOpacityChange: (Int) -> Unit,
    val onXiaobuStyleBlurChange: (Int) -> Unit,
    val onXiaobuFontWeightModeChange: (XiaobuFontWeightMode) -> FeatureMutationResult,
    val onXiaobuFontWeightChange: (Int) -> Unit,
    val onUiScalePercentChange: (Int) -> Unit,
    val onFontSizePercentChange: (Int) -> Unit,
    val onThemeModeChange: (ThemeMode) -> Unit,
    val onAccentColorChange: (AccentColor) -> Unit,
    val onLanguageChange: (AppLanguageMode) -> Unit,
    val onHideModuleFromRecentsChange: (Boolean) -> Unit,
    val onHideModuleLauncherIconChange: (Boolean) -> Unit,
    val onUseFloatingBottomBarChange: (Boolean) -> Unit,
    val onVerboseLogEnabledChange: (Boolean) -> Unit,
    val onAppSelectionsChange: (AppSelectionKey, Set<AppSelection>) -> Unit,
    val onAppSelectionModeChange: (AppSelectionKey, AppSelectionMode) -> Unit,
    val onReset: () -> Unit,
    val onRestartScopeApps: (List<String>) -> Unit,
    val onExportLogs: () -> Unit,
    val onExportSettings: () -> Unit,
    val onImportSettings: () -> Unit,
    val onCheckForUpdates: () -> Unit,
    val onDismissUpdateResult: () -> Unit,
    val onOpenUpdateRelease: (String) -> Unit,
    val onRequestScopes: (Collection<LsposedScope>, (Boolean) -> Unit) -> Boolean,
    val onRefreshModuleScope: () -> ModuleScopeSnapshot,
)

@Composable
internal fun AppRootShell(
    navController: NavController,
    state: DashboardSnapshot,
    moduleActive: Boolean?,
    loadingText: String?,
    updateCheckInProgress: Boolean,
    updateCheckResult: UpdateCheckResult?,
    snackbarState: AppSnackbarState,
    onOpenScopePage: () -> Unit,
    onFeatureEnabledChange: (EnhancementFeature, Boolean) -> Unit,
    onHideCarrierSurfacesChange: (Set<HideCarrierSurface>) -> Unit,
    onHideDataActivityIndicatorTargetsChange:
        (Set<DataActivityIndicatorTarget>) -> Unit,
    onHideDesktopTextTargetsChange: (Set<HideDesktopTextTarget>) -> Unit,
    onHideNotificationTargetsChange: (Set<HideNotificationTarget>) -> Unit,
    onRemoveCountdownTargetsChange: (Set<RemoveCountdownTarget>) -> Unit,
    onNetworkSpeedIntervalChange: (Int) -> Unit,
    onFluidCloudAutoHideSecondsChange: (Int) -> Unit,
    onNotificationCenterDateFormatChange: (String) -> Unit,
    onUiScalePercentChange: (Int) -> Unit,
    onFontSizePercentChange: (Int) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentColorChange: (AccentColor) -> Unit,
    onLanguageChange: (AppLanguageMode) -> Unit,
    onHideModuleFromRecentsChange: (Boolean) -> Unit,
    onHideModuleLauncherIconChange: (Boolean) -> Unit,
    onUseFloatingBottomBarChange: (Boolean) -> Unit,
    onVerboseLogEnabledChange: (Boolean) -> Unit,
    onAppSelectionsChange: (AppSelectionKey, Set<AppSelection>) -> Unit,
    onAppSelectionModeChange: (AppSelectionKey, AppSelectionMode) -> Unit,
    onReset: () -> Unit,
    onRestartScopeApps: (List<String>) -> Unit,
    onExportLogs: () -> Unit,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDismissUpdateResult: () -> Unit,
    onOpenUpdateRelease: (String) -> Unit,
    onRefreshModuleScope: () -> ModuleScopeSnapshot,
    supportedDestinations: Set<FeatureDestination>,
    onOpenFeatureDestination: (FeatureDestination) -> Unit,
) {
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var showResetConfirmation by rememberSaveable { mutableStateOf(false) }
    var showRestartScopeDialog by rememberSaveable { mutableStateOf(false) }
    var showSystemRestartWarning by rememberSaveable { mutableStateOf(false) }
    var pendingSystemRestartPackages by remember { mutableStateOf(listOf<String>()) }
    var appScopeDialogDestination by
        rememberSaveable { mutableStateOf<FeatureDestination?>(null) }
    var appScopeDialogTitle by remember { mutableStateOf("") }
    var appScopeDialogMode by remember { mutableStateOf(AppSelectionMode.ALL_APPS) }
    var restartScopeSelection by remember { mutableStateOf(emptySet<String>()) }
    var restartScopeSnapshot by remember { mutableStateOf<ModuleScopeSnapshot?>(null) }
    val context = LocalContext.current
    val featureSearchState = rememberToolbarSearchState()
    val featureSearchQueryState = rememberSaveable { mutableStateOf("") }
    val saveableStateHolder = rememberSaveableStateHolder()
    val rootBackdrop = rememberPageBackdrop()
    val materialBackdrop = rememberMaterialBackdropProvider(rootBackdrop)
    val popupBlur = rememberPopupMaterialBlur(rootBackdrop)
    val floatingBottomInset = rememberFloatingBottomBarHeight()
    val bottomInset =
        if (state.settings.useFloatingBottomBarEnabled) {
            floatingBottomInset
        } else {
            0.dp
        }
    val controlsEnabled = moduleActive == true
    val hasPendingChanges =
        remember(state.settings) {
            state.settings != EnhancementSettings()
        }
    val restartScopeLoader =
        remember(context) {
            ScopeRestartAppLoader(context)
        }
    val restartScopeCandidatePackages =
        remember {
            ScopeRestartContract.RESTART_DIALOG_PACKAGES
        }
    val restartScopeSelectablePackages =
        remember(restartScopeCandidatePackages, restartScopeSnapshot) {
            val snapshot = restartScopeSnapshot
            if (snapshot?.available == true) {
                restartScopeCandidatePackages.filter { packageName ->
                    ScopeRestartContract.isRestartable(packageName) &&
                        packageName in snapshot.selectedPackages
                }
            } else {
                emptyList()
            }
        }
    val loadedScopeRestartItems by
        produceState<List<ScopeRestartAppItem>?>(
            initialValue = null,
            restartScopeLoader,
            showRestartScopeDialog,
            restartScopeCandidatePackages,
            restartScopeSnapshot,
            state.settings.language,
        ) {
            if (showRestartScopeDialog) {
                value = null
                val snapshot = restartScopeSnapshot
                if (snapshot != null) {
                    value =
                        withContext(Dispatchers.IO) {
                            if (snapshot.available) {
                                restartScopeLoader.load(
                                    packages = restartScopeCandidatePackages,
                                    selectedScopePackages = snapshot.selectedPackages,
                                )
                            } else {
                                restartScopeLoader.unavailable()
                            }
                        }
                }
            }
        }
    val loadingScopeRestartItems =
        remember(state.settings.language) {
            listOf(
                ScopeRestartAppItem(
                    packageName = "",
                    title = I18n.get(Strings.UI_RESTART_SCOPE_LOADING),
                    summary = null,
                    icon = null,
                    enabled = false,
                ),
            )
        }
    val restartScopeItems =
        loadedScopeRestartItems ?: loadingScopeRestartItems
    val restartScopeChecked =
        remember(restartScopeItems, restartScopeSelection) {
            restartScopeItems.map { item ->
                item.enabled && item.packageName in restartScopeSelection
            }
        }
    val restartScopeSelectionCount =
        remember(restartScopeSelectablePackages, restartScopeSelection) {
            restartScopeSelectablePackages.count { packageName ->
                packageName in restartScopeSelection
            }
        }
    val exitFeatureSearch = {
        featureSearchQueryState.value = ""
        featureSearchState.collapse()
    }
    val selectTab: (AppTab) -> Unit = { tab ->
        exitFeatureSearch()
        selectedTab = tab
    }

    LaunchedEffect(moduleActive) {
        if (!controlsEnabled) {
            showResetConfirmation = false
            showRestartScopeDialog = false
            restartScopeSelection = emptySet()
            restartScopeSnapshot = null
        }
    }
    LaunchedEffect(showRestartScopeDialog) {
        if (showRestartScopeDialog && restartScopeSnapshot == null) {
            restartScopeSnapshot = onRefreshModuleScope()
        }
    }

    CompositionLocalProvider(
        LocalAppBottomInset provides bottomInset,
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = COUITheme.colorScheme.backgroundWithCard,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                CompositionLocalProvider(LocalMaterialBackdrop provides materialBackdrop) {
                    AppSnackbarHost(state = snackbarState.hostState)
                }
            },
            bottomBar = {
                CompositionLocalProvider(
                    LocalMaterialBackdrop provides materialBackdrop,
                    LocalPopupMaterialBlur provides popupBlur,
                    LocalPanelMaterialBlur provides popupBlur,
                ) {
                    AppBottomBar(
                        selectedTab = selectedTab,
                        onTabSelected = selectTab,
                        moduleActive = moduleActive,
                        useFloatingBottomBar = state.settings.useFloatingBottomBarEnabled,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
        ) { contentPadding ->
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (state.settings.useFloatingBottomBarEnabled) {
                                Modifier
                            } else {
                                Modifier.padding(contentPadding)
                            },
                        )
                        .then(
                            if (rootBackdrop != null) {
                                Modifier.layerBackdrop(rootBackdrop)
                            } else {
                                Modifier
                            },
                        ),
            ) {
                CompositionLocalProvider(
                    LocalPopupMaterialBlur provides popupBlur,
                    LocalPanelMaterialBlur provides popupBlur,
                ) {
                    ConfirmationDialog(
                        show = showResetConfirmation,
                        title = I18n.get(Strings.UI_RESET_CONFIRM_TITLE),
                        summary = I18n.get(Strings.UI_RESET_CONFIRM_SUMMARY),
                        confirmText = I18n.get(Strings.UI_RESET),
                        destructive = true,
                        onDismissRequest = { showResetConfirmation = false },
                        onConfirm = {
                            showResetConfirmation = false
                            onReset()
                        },
                    )
                    UpdateCheckDialog(
                        result = updateCheckResult,
                        onDismissRequest = onDismissUpdateResult,
                        onOpenRelease = onOpenUpdateRelease,
                    )
                    ScopeRestartMultiChoiceDialog(
                        show = showRestartScopeDialog,
                        items = restartScopeItems,
                        checked = restartScopeChecked,
                        onCheckedChange = { index, checked ->
                            val item = restartScopeItems.getOrNull(index)
                            val packageName =
                                item
                                    ?.takeIf { value -> value.enabled }
                                    ?.packageName
                                    ?.takeIf { value -> value.isNotEmpty() }
                            if (packageName != null) {
                                restartScopeSelection =
                                    if (checked) {
                                        restartScopeSelection + packageName
                                    } else {
                                        restartScopeSelection - packageName
                                    }
                            }
                        },
                        onSelectAllChange = { checked ->
                            restartScopeSelection =
                                if (checked) {
                                    restartScopeSelectablePackages.toSet()
                                } else {
                                    emptySet()
                                }
                        },
                        title = I18n.get(Strings.UI_RESTART_SCOPE_SELECT_TITLE),
                        summary =
                            I18n.format(
                                Strings.UI_RESTART_SCOPE_SELECT_COUNT,
                                "count" to
                                    restartScopeSelectionCount.toString(),
                            ),
                        positive =
                            DialogButtonBarAction(
                                text = I18n.get(Strings.UI_RESTART_SCOPE_SELECT_ACTION),
                                enabled =
                                    restartScopeSelectionCount > 0,
                                recommended = true,
                                onClick = {
                                    val packages =
                                        ScopeRestartContract.normalizeScopedRestartPackages(
                                            requestedPackageNames = restartScopeSelection,
                                            selectedScopePackages =
                                                restartScopeSnapshot?.selectedPackages.orEmpty(),
                                        )
                                    showRestartScopeDialog = false
                                    restartScopeSelection = emptySet()
                                    restartScopeSnapshot = null
                                    if (SYSTEM_FRAMEWORK_SCOPE in packages) {
                                        pendingSystemRestartPackages =
                                            listOf(SYSTEM_FRAMEWORK_SCOPE)
                                        showSystemRestartWarning = true
                                    } else if (packages.isNotEmpty()) {
                                        onRestartScopeApps(packages)
                                    }
                                },
                            ),
                        negative =
                            DialogButtonBarAction(
                                text = I18n.get(Strings.UI_CANCEL),
                                onClick = {
                                    showRestartScopeDialog = false
                                    restartScopeSelection = emptySet()
                                    restartScopeSnapshot = null
                                },
                            ),
                        onDismissRequest = {
                            showRestartScopeDialog = false
                            restartScopeSelection = emptySet()
                            restartScopeSnapshot = null
                        },
                    )
                    ConfirmationDialog(
                        show = showSystemRestartWarning,
                        title = I18n.get(Strings.UI_RESTART_SCOPE_SYSTEM_RESTART_TITLE),
                        summary = I18n.get(Strings.UI_RESTART_SCOPE_SYSTEM_RESTART_SUMMARY),
                        confirmText = I18n.get(Strings.UI_CONFIRM),
                        destructive = false,
                        onDismissRequest = {
                            showSystemRestartWarning = false
                            pendingSystemRestartPackages = emptyList()
                        },
                        onConfirm = {
                            showSystemRestartWarning = false
                            val packages = pendingSystemRestartPackages
                            pendingSystemRestartPackages = emptyList()
                            if (packages.isNotEmpty()) {
                                onRestartScopeApps(packages)
                            }
                        },
                    )
                    AppScopeModeDialog(
                        show = appScopeDialogDestination != null,
                        title = appScopeDialogTitle,
                        currentMode = appScopeDialogMode,
                        onDismissRequest = { appScopeDialogDestination = null },
                        onModeSelected = { mode ->
                            val key = appScopeDialogDestination?.appSelectionKey()
                            appScopeDialogMode = mode
                            appScopeDialogDestination = null
                            if (key != null) {
                                onAppSelectionModeChange(key, mode)
                                val feature = key.feature()
                                if (!state.settings.isFeatureEnabled(feature)) {
                                    onFeatureEnabledChange(feature, true)
                                }
                                if (mode == AppSelectionMode.SELECTED_APPS) {
                                    navController.push(AppRoute.AppPicker(key.name))
                                }
                            }
                        },
                    )
                    AppLoadingDialog(
                        show = loadingText != null,
                        text = loadingText.orEmpty(),
                    )
                }
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        val forward = targetState.ordinal > initialState.ordinal
                        (
                            slideInHorizontally(
                                animationSpec = tween(durationMillis = 300, easing = EaseInOut),
                            ) { fullWidth ->
                                if (forward) fullWidth else -fullWidth
                            } togetherWith
                                slideOutHorizontally(
                                    animationSpec =
                                        tween(durationMillis = 300, easing = EaseInOut),
                                ) { fullWidth ->
                                    if (forward) -fullWidth else fullWidth
                                }
                        )
                    },
                    modifier = Modifier.fillMaxSize(),
                    label = "root-tab",
                ) { tab ->
                    saveableStateHolder.SaveableStateProvider(tab.name) {
                        when (tab) {
                            AppTab.FEATURES -> {
                                DashboardScreen(
                                    state = state,
                                    moduleActive = moduleActive,
                                    searchState = featureSearchState,
                                    queryState = featureSearchQueryState,
                                    onQueryChange = { featureSearchQueryState.value = it },
                                    onFeatureEnabledChange = onFeatureEnabledChange,
                                    onHideCarrierSurfacesChange =
                                        onHideCarrierSurfacesChange,
                                    onHideDataActivityIndicatorTargetsChange =
                                        onHideDataActivityIndicatorTargetsChange,
                                    onHideDesktopTextTargetsChange =
                                        onHideDesktopTextTargetsChange,
                                    onHideNotificationTargetsChange =
                                        onHideNotificationTargetsChange,
                                    onRemoveCountdownTargetsChange =
                                        onRemoveCountdownTargetsChange,
                                    onFluidCloudAutoHideSecondsChange =
                                        onFluidCloudAutoHideSecondsChange,
                                    onNotificationCenterDateFormatChange =
                                        onNotificationCenterDateFormatChange,
                                    onNetworkSpeedIntervalChange =
                                        onNetworkSpeedIntervalChange,
                                    supportedDestinations = supportedDestinations,
                                    onOpenFeatureDestination = { destination ->
                                        exitFeatureSearch()
                                        if (
                                            destination ==
                                                FeatureDestination.HIDE_DESKTOP_APPS
                                        ) {
                                            if (
                                                !state.settings.isFeatureEnabled(
                                                    EnhancementFeature.HIDE_DESKTOP_APPS,
                                                )
                                            ) {
                                                onFeatureEnabledChange(
                                                    EnhancementFeature.HIDE_DESKTOP_APPS,
                                                    true,
                                                )
                                            }
                                            onOpenFeatureDestination(destination)
                                        } else if (destination.appSelectionKey() != null) {
                                            appScopeDialogDestination = destination
                                            appScopeDialogTitle =
                                                I18n.get(destination.appSelectionKey()?.titleKey().orEmpty())
                                            appScopeDialogMode =
                                                state.settings.selectionMode(
                                                    destination.appSelectionKey()!!,
                                                )
                                        } else {
                                            onOpenFeatureDestination(destination)
                                        }
                                    },
                                )
                            }
                            AppTab.HOME -> {
                                HomeScreen(
                                    state = state,
                                    moduleActive = moduleActive,
                                    updateCheckInProgress = updateCheckInProgress,
                                    onCheckForUpdates = onCheckForUpdates,
                                    onOpenScopePage = onOpenScopePage,
                                    onOpenFeaturesPage = { selectTab(AppTab.FEATURES) },
                                    hasPendingChanges = hasPendingChanges,
                                    onRequestReset = { showResetConfirmation = true },
                                    onRequestRestartScopeApps = {
                                        restartScopeSelection = emptySet()
                                        restartScopeSnapshot = onRefreshModuleScope()
                                        showSystemRestartWarning = false
                                        showRestartScopeDialog = true
                                    },
                                    onExportLogs = onExportLogs,
                                )
                            }
                            AppTab.SETTINGS -> {
                                SettingsScreen(
                                    state = state,
                                    onUiScalePercentChange = onUiScalePercentChange,
                                    onFontSizePercentChange = onFontSizePercentChange,
                                    onThemeModeChange = onThemeModeChange,
                                    onAccentColorChange = onAccentColorChange,
                                    onLanguageChange = onLanguageChange,
                                    onHideModuleFromRecentsChange =
                                        onHideModuleFromRecentsChange,
                                    onHideModuleLauncherIconChange =
                                        onHideModuleLauncherIconChange,
                                    onUseFloatingBottomBarChange =
                                        onUseFloatingBottomBarChange,
                                    onVerboseLogEnabledChange = onVerboseLogEnabledChange,
                                    onExportSettings = onExportSettings,
                                    onImportSettings = onImportSettings,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
