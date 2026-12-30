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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.FeatureDestination
import com.lookie.oenhance.contract.HideCarrierSurface
import com.lookie.oenhance.contract.HideDesktopTextTarget
import com.lookie.oenhance.contract.HideNotificationTarget
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.LsposedScope
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.RemoveCountdownTarget
import com.lookie.oenhance.contract.ScopeRestartContract
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.contract.SYSTEM_FRAMEWORK_SCOPE
import com.lookie.oenhance.contract.ThemeMode
import com.lookie.oenhance.contract.XiaobuFontWeightMode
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
import io.github.suqi8.coui.kmp.nav.core.NavDisplay
import io.github.suqi8.coui.kmp.nav.core.NavEntryBuilder
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

@Composable
fun AppNavigation(
    navController: NavController,
    state: DashboardSnapshot,
    statusBarVisibleIconSlots: StateFlow<Set<String>>,
    moduleActive: Boolean?,
    loadingText: String?,
    updateCheckInProgress: Boolean,
    updateCheckResult: UpdateCheckResult?,
    snackbarState: AppSnackbarState,
    supportedExternalDestinations: Set<FeatureDestination>,
    onOpenExternalDestination: (FeatureDestination) -> Unit,
    onFeatureEnabledChange: (EnhancementFeature, Boolean) -> FeatureMutationResult,
    onHideCarrierSurfacesChange: (Set<HideCarrierSurface>) -> Unit,
    onHideDesktopTextTargetsChange: (Set<HideDesktopTextTarget>) -> Unit,
    onHideNotificationTargetsChange: (Set<HideNotificationTarget>) -> Unit,
    onRemoveCountdownTargetsChange: (Set<RemoveCountdownTarget>) -> Unit,
    onNetworkSpeedIntervalChange: (Int) -> Unit,
    onFluidCloudAutoHideSecondsChange: (Int) -> Unit,
    onStatusBarIconOrderChange: (List<String>, Set<String>) -> Unit,
    onStatusBarIconOnlyVisibleChange: (Boolean) -> Unit,
    onStatusBarIconHiddenChange: (String, Boolean) -> Unit,
    onCorePatchOptionChange: (CorePatchOption, Boolean) -> FeatureMutationResult,
    onXiaobuSmartCornersChange: (Boolean) -> FeatureMutationResult,
    onXiaobuCustomStyleChange: (Boolean) -> FeatureMutationResult,
    onXiaobuStyleOpacityChange: (Int) -> Unit,
    onXiaobuStyleBlurChange: (Int) -> Unit,
    onXiaobuFontWeightModeChange: (XiaobuFontWeightMode) -> FeatureMutationResult,
    onXiaobuFontWeightChange: (Int) -> Unit,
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
    onRequestScopes: (Collection<LsposedScope>, (Boolean) -> Unit) -> Boolean,
    onRefreshModuleScope: () -> ModuleScopeSnapshot,
    modifier: Modifier = Modifier,
) {
    var scopeBlockedResult by remember { mutableStateOf<FeatureMutationResult?>(null) }
    val reportMutationResult: (FeatureMutationResult) -> Unit = { result ->
        if (result != FeatureMutationResult.Applied) {
            scopeBlockedResult = result
        }
    }
    val rootBackdrop = rememberPageBackdrop()
    val rootMaterialBackdrop = rememberMaterialBackdropProvider(rootBackdrop)
    val rootPopupBlur = rememberPopupMaterialBlur(rootBackdrop)
    val parameters =
        rememberUpdatedState(
            AppRootParameters(
                state = state,
                statusBarVisibleIconSlots = statusBarVisibleIconSlots,
                moduleActive = moduleActive,
                loadingText = loadingText,
                updateCheckInProgress = updateCheckInProgress,
                updateCheckResult = updateCheckResult,
                snackbarState = snackbarState,
                supportedExternalDestinations = supportedExternalDestinations,
                onOpenExternalDestination = onOpenExternalDestination,
                onFeatureEnabledChange = onFeatureEnabledChange,
                onHideCarrierSurfacesChange = onHideCarrierSurfacesChange,
                onHideDesktopTextTargetsChange = onHideDesktopTextTargetsChange,
                onHideNotificationTargetsChange = onHideNotificationTargetsChange,
                onRemoveCountdownTargetsChange = onRemoveCountdownTargetsChange,
                onNetworkSpeedIntervalChange = onNetworkSpeedIntervalChange,
                onFluidCloudAutoHideSecondsChange = onFluidCloudAutoHideSecondsChange,
                onStatusBarIconOrderChange = onStatusBarIconOrderChange,
                onStatusBarIconOnlyVisibleChange =
                    onStatusBarIconOnlyVisibleChange,
                onStatusBarIconHiddenChange =
                    onStatusBarIconHiddenChange,
                onCorePatchOptionChange = onCorePatchOptionChange,
                onXiaobuSmartCornersChange = onXiaobuSmartCornersChange,
                onXiaobuCustomStyleChange = onXiaobuCustomStyleChange,
                onXiaobuStyleOpacityChange = onXiaobuStyleOpacityChange,
                onXiaobuStyleBlurChange = onXiaobuStyleBlurChange,
                onXiaobuFontWeightModeChange = onXiaobuFontWeightModeChange,
                onXiaobuFontWeightChange = onXiaobuFontWeightChange,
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
                onAppSelectionsChange = onAppSelectionsChange,
                onAppSelectionModeChange = onAppSelectionModeChange,
                onReset = onReset,
                onRestartScopeApps = onRestartScopeApps,
                onExportLogs = onExportLogs,
                onExportSettings = onExportSettings,
                onImportSettings = onImportSettings,
                onCheckForUpdates = onCheckForUpdates,
                onDismissUpdateResult = onDismissUpdateResult,
                onOpenUpdateRelease = onOpenUpdateRelease,
                onRequestScopes = onRequestScopes,
                onRefreshModuleScope = onRefreshModuleScope,
            ),
        )
    val routes: NavEntryBuilder.() -> Unit =
        remember {
            {
                entry<AppRoute.RootShell> {
                    val current = parameters.value
                    AppRootShell(
                        navController = navController,
                        state = current.state,
                        moduleActive = current.moduleActive,
                        loadingText = current.loadingText,
                        updateCheckInProgress = current.updateCheckInProgress,
                        updateCheckResult = current.updateCheckResult,
                        snackbarState = current.snackbarState,
                        onFeatureEnabledChange = { feature, enabled ->
                            reportMutationResult(
                                current.onFeatureEnabledChange(feature, enabled),
                            )
                        },
                        onHideCarrierSurfacesChange =
                            current.onHideCarrierSurfacesChange,
                        onHideDesktopTextTargetsChange =
                            current.onHideDesktopTextTargetsChange,
                        onHideNotificationTargetsChange =
                            current.onHideNotificationTargetsChange,
                        onRemoveCountdownTargetsChange =
                            current.onRemoveCountdownTargetsChange,
                        onFluidCloudAutoHideSecondsChange =
                            current.onFluidCloudAutoHideSecondsChange,
                        onNetworkSpeedIntervalChange =
                            current.onNetworkSpeedIntervalChange,
                        onAppSelectionsChange = current.onAppSelectionsChange,
                        onAppSelectionModeChange =
                            current.onAppSelectionModeChange,
                        onUiScalePercentChange = current.onUiScalePercentChange,
                        onFontSizePercentChange = current.onFontSizePercentChange,
                        onThemeModeChange = current.onThemeModeChange,
                        onAccentColorChange = current.onAccentColorChange,
                        onLanguageChange = current.onLanguageChange,
                        onHideModuleFromRecentsChange =
                            current.onHideModuleFromRecentsChange,
                        onHideModuleLauncherIconChange =
                            current.onHideModuleLauncherIconChange,
                        onUseFloatingBottomBarChange =
                            current.onUseFloatingBottomBarChange,
                        onVerboseLogEnabledChange = current.onVerboseLogEnabledChange,
                        onReset = current.onReset,
                        onRestartScopeApps = current.onRestartScopeApps,
                        onExportLogs = current.onExportLogs,
                        onExportSettings = current.onExportSettings,
                        onImportSettings = current.onImportSettings,
                        onCheckForUpdates = current.onCheckForUpdates,
                        onDismissUpdateResult = current.onDismissUpdateResult,
                        onOpenUpdateRelease = current.onOpenUpdateRelease,
                        onRefreshModuleScope = current.onRefreshModuleScope,
                        onOpenScopePage = { navController.push(AppRoute.Scope) },
                        supportedDestinations =
                            current.supportedExternalDestinations +
                                setOf(
                                    FeatureDestination.CORE_PATCH_PAGE,
                                    FeatureDestination.XIAOBU_MATERIAL_PAGE,
                                    FeatureDestination.STATUS_BAR_ICON_ORDER,
                                    FeatureDestination.DARK_SPLASH_EXCLUDED_APPS,
                                    FeatureDestination.ALLOW_ALL_APPS_FLOATING_WINDOW_APPS,
                                    FeatureDestination.ALLOW_ALL_APPS_SPLIT_SCREEN_APPS,
                                    FeatureDestination.DISABLE_APP_BRIGHTNESS_APPS,
                                    FeatureDestination.HIDE_DESKTOP_APPS,
                                ),
                        onOpenFeatureDestination = { destination ->
                            when (destination) {
                                FeatureDestination.CORE_PATCH_PAGE -> {
                                    navController.push(AppRoute.CorePatch)
                                }
                                FeatureDestination.XIAOBU_MATERIAL_PAGE -> {
                                    navController.push(AppRoute.XiaobuMaterial)
                                }
                                FeatureDestination.STATUS_BAR_ICON_ORDER -> {
                                    navController.push(AppRoute.StatusBarIconOrder)
                                }
                                FeatureDestination.DARK_SPLASH_EXCLUDED_APPS -> {
                                    navController.push(
                                        AppRoute.AppPicker(
                                            AppSelectionKey.DARK_SPLASH_EXCLUDED_APPS.name,
                                        ),
                                    )
                                }
                                FeatureDestination.ALLOW_ALL_APPS_FLOATING_WINDOW_APPS -> {
                                    navController.push(
                                        AppRoute.AppPicker(
                                            AppSelectionKey.ALLOW_ALL_APPS_FLOATING_WINDOW.name,
                                        ),
                                    )
                                }
                                FeatureDestination.ALLOW_ALL_APPS_SPLIT_SCREEN_APPS -> {
                                    navController.push(
                                        AppRoute.AppPicker(
                                            AppSelectionKey.ALLOW_ALL_APPS_SPLIT_SCREEN.name,
                                        ),
                                    )
                                }
                                FeatureDestination.DISABLE_APP_BRIGHTNESS_APPS -> {
                                    navController.push(
                                        AppRoute.AppPicker(
                                            AppSelectionKey.DISABLE_APP_BRIGHTNESS.name,
                                        ),
                                    )
                                }
                                FeatureDestination.HIDE_DESKTOP_APPS -> {
                                    navController.push(
                                        AppRoute.AppPicker(
                                            AppSelectionKey.HIDE_DESKTOP_APPS.name,
                                        ),
                                    )
                                }
                                else -> {
                                    current.onOpenExternalDestination(destination)
                                }
                            }
                        },
                    )
                }
                entry<AppRoute.CorePatch> {
                    val current = parameters.value
                    CorePatchScreen(
                        state = current.state,
                        moduleActive = current.moduleActive,
                        onOptionChange = { option, enabled ->
                            reportMutationResult(
                                current.onCorePatchOptionChange(option, enabled),
                            )
                        },
                        onEnabledChange = { enabled ->
                            reportMutationResult(
                                current.onFeatureEnabledChange(
                                    EnhancementFeature.CORE_PATCH,
                                    enabled,
                                ),
                            )
                        },
                        onBack = { navController.pop() },
                    )
                }
                entry<AppRoute.XiaobuMaterial> {
                    val current = parameters.value
                    XiaobuMaterialScreen(
                        state = current.state,
                        moduleActive = current.moduleActive,
                        onEnabledChange = { enabled ->
                            reportMutationResult(
                                current.onFeatureEnabledChange(
                                    EnhancementFeature.XIAOBU_MATERIAL,
                                    enabled,
                                ),
                            )
                        },
                        onSmartCornersChange = { enabled ->
                            reportMutationResult(
                                current.onXiaobuSmartCornersChange(enabled),
                            )
                        },
                        onCustomStyleChange = { enabled ->
                            reportMutationResult(
                                current.onXiaobuCustomStyleChange(enabled),
                            )
                        },
                        onStyleOpacityChange =
                            current.onXiaobuStyleOpacityChange,
                        onStyleBlurChange = current.onXiaobuStyleBlurChange,
                        onFontWeightModeChange = { mode ->
                            reportMutationResult(
                                current.onXiaobuFontWeightModeChange(
                                    mode,
                                ),
                            )
                        },
                        onFontWeightChange = current.onXiaobuFontWeightChange,
                        onBack = { navController.pop() },
                    )
                }
                entry<AppRoute.StatusBarIconOrder> {
                    val current = parameters.value
                    val visibleSlots by
                        current.statusBarVisibleIconSlots.collectAsState()
                    StatusBarIconOrderScreen(
                        state = current.state,
                        visibleSlots = visibleSlots,
                        moduleActive = current.moduleActive,
                        onEnabledChange = { enabled ->
                            reportMutationResult(
                                current.onFeatureEnabledChange(
                                    EnhancementFeature.STATUS_BAR_ICON_SORT,
                                    enabled,
                                ),
                            )
                        },
                        onOrderChange = current.onStatusBarIconOrderChange,
                        onOnlyVisibleChange =
                            current.onStatusBarIconOnlyVisibleChange,
                        onHiddenChange = current.onStatusBarIconHiddenChange,
                        onBack = { navController.pop() },
                    )
                }
                entry<AppRoute.Scope> {
                    val current = parameters.value
                    ScopeScreen(
                        selectedScopes =
                            current.state.scopePackages
                                .mapNotNull { identifier ->
                                    LsposedScope.entries.firstOrNull { it.identifier == identifier }
                                }
                                .toSet(),
                        scopeAvailability = current.state.moduleRuntime.available,
                        onRequestScopes = { scopes ->
                            current.onRequestScopes(scopes) {}
                        },
                        onRefreshScopes = {
                            logModuleScopeRefresh(current.onRefreshModuleScope())
                        },
                        onBack = { navController.pop() },
                    )
                }
                entry<AppRoute.AppPicker> { route ->
                    val current = parameters.value
                    val selectionKey =
                        runCatching { AppSelectionKey.valueOf(route.selectionKey) }
                            .getOrNull()
                    LaunchedEffect(selectionKey) {
                        if (selectionKey == null) {
                            navController.pop()
                        }
                    }
                    selectionKey?.let { key ->
                        AppPickerScreen(
                            title =
                                when (key) {
                                    AppSelectionKey.DARK_SPLASH_APPS,
                                    AppSelectionKey.DARK_SPLASH_EXCLUDED_APPS ->
                                        I18n.get(Strings.FEATURE_DARK_SPLASH_TITLE)
                                    AppSelectionKey.ALLOW_ALL_APPS_FLOATING_WINDOW ->
                                        I18n.get(
                                            Strings.FEATURE_ALLOW_ALL_APPS_FLOATING_WINDOW_TITLE,
                                        )
                                    AppSelectionKey.ALLOW_ALL_APPS_SPLIT_SCREEN ->
                                        I18n.get(
                                            Strings.FEATURE_ALLOW_ALL_APPS_SPLIT_SCREEN_TITLE,
                                        )
                                    AppSelectionKey.DISABLE_APP_BRIGHTNESS ->
                                        I18n.get(Strings.FEATURE_DISABLE_APP_BRIGHTNESS_TITLE)
                                    AppSelectionKey.HIDE_DESKTOP_APPS ->
                                        I18n.get(Strings.FEATURE_HIDE_DESKTOP_APPS_TITLE)
                                },
                            selectionKey = key,
                        selected = current.state.settings.appSelections(key),
                            onSelectedChange = { selections ->
                                current.onAppSelectionsChange(key, selections)
                            },
                            onBack = { navController.pop() },
                        )
                    }
                }
            }
        }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .then(
                        if (rootBackdrop != null) {
                            Modifier.layerBackdrop(rootBackdrop)
                        } else {
                            Modifier
                        },
                    ),
        ) {
            CompositionLocalProvider(
                LocalMaterialBackdrop provides rootMaterialBackdrop,
                LocalPopupMaterialBlur provides rootPopupBlur,
                LocalPanelMaterialBlur provides rootPopupBlur,
            ) {
                NavDisplay(
                    navController = navController,
                    modifier = Modifier.fillMaxSize(),
                    onBack = { navController.pop() },
                    content = routes,
                )
                FeatureScopeBlockedDialog(
                    result = scopeBlockedResult,
                    onDismissRequest = { scopeBlockedResult = null },
                )
            }
        }
    }
}

private fun logModuleScopeRefresh(snapshot: ModuleScopeSnapshot) {
    OEnhanceLog.d {
        "刷新模块作用域：available=${snapshot.available}, selected=${snapshot.selectedPackages.size}"
    }
}

private data class AppRootParameters(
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
    val onHideDesktopTextTargetsChange: (Set<HideDesktopTextTarget>) -> Unit,
    val onHideNotificationTargetsChange: (Set<HideNotificationTarget>) -> Unit,
    val onRemoveCountdownTargetsChange: (Set<RemoveCountdownTarget>) -> Unit,
    val onNetworkSpeedIntervalChange: (Int) -> Unit,
    val onFluidCloudAutoHideSecondsChange: (Int) -> Unit,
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
private fun AppRootShell(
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
    onHideDesktopTextTargetsChange: (Set<HideDesktopTextTarget>) -> Unit,
    onHideNotificationTargetsChange: (Set<HideNotificationTarget>) -> Unit,
    onRemoveCountdownTargetsChange: (Set<RemoveCountdownTarget>) -> Unit,
    onNetworkSpeedIntervalChange: (Int) -> Unit,
    onFluidCloudAutoHideSecondsChange: (Int) -> Unit,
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
            ScopeRestartContract.RESTARTABLE_SCOPE_PACKAGES
        }
    val restartScopeSelectablePackages =
        remember(restartScopeCandidatePackages, restartScopeSnapshot) {
            val snapshot = restartScopeSnapshot
            if (snapshot?.available == true) {
                restartScopeCandidatePackages.filter { packageName ->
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
                                    onHideDesktopTextTargetsChange =
                                        onHideDesktopTextTargetsChange,
                                    onHideNotificationTargetsChange =
                                        onHideNotificationTargetsChange,
                                    onRemoveCountdownTargetsChange =
                                        onRemoveCountdownTargetsChange,
                                    onFluidCloudAutoHideSecondsChange =
                                        onFluidCloudAutoHideSecondsChange,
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
                                                destination.appScopeTitle()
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
