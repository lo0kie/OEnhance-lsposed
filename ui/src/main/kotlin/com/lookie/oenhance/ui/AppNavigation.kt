package com.lookie.oenhance.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.lookie.oenhance.contract.AccentColor
import com.lookie.oenhance.contract.AppLanguageMode
import com.lookie.oenhance.contract.AppSelection
import com.lookie.oenhance.contract.AppSelectionKey
import com.lookie.oenhance.contract.titleKey
import com.lookie.oenhance.contract.AppSelectionMode
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.DashboardSnapshot
import com.lookie.oenhance.contract.DataActivityIndicatorTarget
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.FeatureDestination
import com.lookie.oenhance.contract.HideCarrierSurface
import com.lookie.oenhance.contract.HideDesktopTextTarget
import com.lookie.oenhance.contract.HideNotificationTarget
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.LsposedScope
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.RemoveCountdownTarget
import com.lookie.oenhance.contract.ThemeMode
import com.lookie.oenhance.contract.XiaobuFontWeightMode
import com.lookie.oenhance.domain.FeatureMutationResult
import com.lookie.oenhance.domain.ModuleScopeSnapshot
import com.lookie.oenhance.domain.UpdateCheckResult
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.LocalPanelMaterialBlur
import io.github.suqi8.coui.kmp.effect.LocalPopupMaterialBlur
import io.github.suqi8.coui.kmp.nav.core.NavController
import io.github.suqi8.coui.kmp.nav.core.NavDisplay
import io.github.suqi8.coui.kmp.nav.core.NavEntryBuilder
import kotlinx.coroutines.flow.StateFlow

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
    onHideDataActivityIndicatorTargetsChange: (Set<DataActivityIndicatorTarget>) -> Unit,
    onHideDesktopTextTargetsChange: (Set<HideDesktopTextTarget>) -> Unit,
    onHideNotificationTargetsChange: (Set<HideNotificationTarget>) -> Unit,
    onRemoveCountdownTargetsChange: (Set<RemoveCountdownTarget>) -> Unit,
    onNetworkSpeedIntervalChange: (Int) -> Unit,
    onFluidCloudAutoHideSecondsChange: (Int) -> Unit,
    onNotificationCenterDateFormatChange: (String) -> Unit,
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
                onHideDataActivityIndicatorTargetsChange =
                    onHideDataActivityIndicatorTargetsChange,
                onHideDesktopTextTargetsChange = onHideDesktopTextTargetsChange,
                onHideNotificationTargetsChange = onHideNotificationTargetsChange,
                onRemoveCountdownTargetsChange = onRemoveCountdownTargetsChange,
                onNetworkSpeedIntervalChange = onNetworkSpeedIntervalChange,
                onFluidCloudAutoHideSecondsChange = onFluidCloudAutoHideSecondsChange,
                onNotificationCenterDateFormatChange =
                    onNotificationCenterDateFormatChange,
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
                        onHideDataActivityIndicatorTargetsChange =
                            current.onHideDataActivityIndicatorTargetsChange,
                        onHideDesktopTextTargetsChange =
                            current.onHideDesktopTextTargetsChange,
                        onHideNotificationTargetsChange =
                            current.onHideNotificationTargetsChange,
                        onRemoveCountdownTargetsChange =
                            current.onRemoveCountdownTargetsChange,
                        onFluidCloudAutoHideSecondsChange =
                            current.onFluidCloudAutoHideSecondsChange,
                        onNotificationCenterDateFormatChange =
                            current.onNotificationCenterDateFormatChange,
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
                            title = I18n.get(key.titleKey()),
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
