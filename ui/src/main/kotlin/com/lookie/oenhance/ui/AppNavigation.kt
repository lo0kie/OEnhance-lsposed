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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.DashboardSnapshot
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.FeatureDestination
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.LsposedScope
import com.lookie.oenhance.contract.ScopeRestartContract
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.contract.ThemeMode
import com.lookie.oenhance.domain.FeatureMutationResult
import com.lookie.oenhance.domain.UpdateCheckResult
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.SnackbarHost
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
import kotlinx.coroutines.withContext

@Composable
fun AppNavigation(
    navController: NavController,
    state: DashboardSnapshot,
    moduleActive: Boolean?,
    loadingText: String?,
    updateCheckInProgress: Boolean,
    updateCheckResult: UpdateCheckResult?,
    snackbarState: AppSnackbarState,
    supportedExternalDestinations: Set<FeatureDestination>,
    onOpenExternalDestination: (FeatureDestination) -> Unit,
    onFeatureEnabledChange: (EnhancementFeature, Boolean) -> FeatureMutationResult,
    onStatusBarIconOrderChange: (List<String>, Set<String>) -> Unit,
    onStatusBarIconOnlyVisibleChange: (Boolean) -> Unit,
    onStatusBarIconHiddenChange: (String, Boolean) -> Unit,
    onCorePatchOptionChange: (CorePatchOption, Boolean) -> FeatureMutationResult,
    onXiaobuSmartCornersChange: (Boolean) -> FeatureMutationResult,
    onXiaobuCustomStyleChange: (Boolean) -> FeatureMutationResult,
    onXiaobuStyleOpacityChange: (Int) -> Unit,
    onXiaobuStyleBlurChange: (Int) -> Unit,
    onUiScalePercentChange: (Int) -> Unit,
    onFontSizePercentChange: (Int) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentColorChange: (AccentColor) -> Unit,
    onLanguageChange: (AppLanguageMode) -> Unit,
    onHideModuleFromRecentsChange: (Boolean) -> Unit,
    onReset: () -> Unit,
    onRestartScopeApps: (List<String>) -> Unit,
    onExportLogs: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDismissUpdateResult: () -> Unit,
    onOpenUpdateRelease: (String) -> Unit,
    onRequestScopes: (Collection<LsposedScope>, (Boolean) -> Unit) -> Boolean,
    onRefreshModuleScope: () -> Unit,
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
                moduleActive = moduleActive,
                loadingText = loadingText,
                updateCheckInProgress = updateCheckInProgress,
                updateCheckResult = updateCheckResult,
                snackbarState = snackbarState,
                supportedExternalDestinations = supportedExternalDestinations,
                onOpenExternalDestination = onOpenExternalDestination,
                onFeatureEnabledChange = onFeatureEnabledChange,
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
                onUiScalePercentChange = onUiScalePercentChange,
                onFontSizePercentChange = onFontSizePercentChange,
                onThemeModeChange = onThemeModeChange,
                onAccentColorChange = onAccentColorChange,
                onLanguageChange = onLanguageChange,
                onHideModuleFromRecentsChange =
                    onHideModuleFromRecentsChange,
                onReset = onReset,
                onRestartScopeApps = onRestartScopeApps,
                onExportLogs = onExportLogs,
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
                        onUiScalePercentChange = current.onUiScalePercentChange,
                        onFontSizePercentChange = current.onFontSizePercentChange,
                        onThemeModeChange = current.onThemeModeChange,
                        onAccentColorChange = current.onAccentColorChange,
                        onLanguageChange = current.onLanguageChange,
                        onHideModuleFromRecentsChange =
                            current.onHideModuleFromRecentsChange,
                        onReset = current.onReset,
                        onRestartScopeApps = current.onRestartScopeApps,
                        onExportLogs = current.onExportLogs,
                        onCheckForUpdates = current.onCheckForUpdates,
                        onDismissUpdateResult = current.onDismissUpdateResult,
                        onOpenUpdateRelease = current.onOpenUpdateRelease,
                        onOpenScopePage = { navController.push(AppRoute.Scope) },
                        supportedDestinations =
                            current.supportedExternalDestinations +
                                setOf(
                                    FeatureDestination.CORE_PATCH_PAGE,
                                    FeatureDestination.SCREEN_CAPTURE_PAGE,
                                    FeatureDestination.XIAOBU_MATERIAL_PAGE,
                                    FeatureDestination.STATUS_BAR_ICON_ORDER,
                                ),
                        onOpenFeatureDestination = { destination ->
                            when (destination) {
                                FeatureDestination.CORE_PATCH_PAGE -> {
                                    navController.push(AppRoute.CorePatch)
                                }
                                FeatureDestination.SCREEN_CAPTURE_PAGE -> {
                                    navController.push(AppRoute.ScreenCapture)
                                }
                                FeatureDestination.XIAOBU_MATERIAL_PAGE -> {
                                    navController.push(AppRoute.XiaobuMaterial)
                                }
                                FeatureDestination.STATUS_BAR_ICON_ORDER -> {
                                    navController.push(AppRoute.StatusBarIconOrder)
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
                        onBack = { navController.pop() },
                    )
                }
                entry<AppRoute.ScreenCapture> {
                    val current = parameters.value
                    ScreenCaptureScreen(
                        state = current.state,
                        moduleActive = current.moduleActive,
                        onEnabledChange = { enabled ->
                            reportMutationResult(
                                current.onFeatureEnabledChange(
                                    EnhancementFeature.ALLOW_SCREEN_CAPTURE,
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
                        onBack = { navController.pop() },
                    )
                }
                entry<AppRoute.StatusBarIconOrder> {
                    val current = parameters.value
                    StatusBarIconOrderScreen(
                        state = current.state,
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
                        onRefreshScopes = current.onRefreshModuleScope,
                        onBack = { navController.pop() },
                    )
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

private data class AppRootParameters(
    val state: DashboardSnapshot,
    val moduleActive: Boolean?,
    val loadingText: String?,
    val updateCheckInProgress: Boolean,
    val updateCheckResult: UpdateCheckResult?,
    val snackbarState: AppSnackbarState,
    val supportedExternalDestinations: Set<FeatureDestination>,
    val onOpenExternalDestination: (FeatureDestination) -> Unit,
    val onFeatureEnabledChange: (EnhancementFeature, Boolean) -> FeatureMutationResult,
    val onStatusBarIconOrderChange: (List<String>, Set<String>) -> Unit,
    val onStatusBarIconOnlyVisibleChange: (Boolean) -> Unit,
    val onStatusBarIconHiddenChange: (String, Boolean) -> Unit,
    val onCorePatchOptionChange: (CorePatchOption, Boolean) -> FeatureMutationResult,
    val onXiaobuSmartCornersChange: (Boolean) -> FeatureMutationResult,
    val onXiaobuCustomStyleChange: (Boolean) -> FeatureMutationResult,
    val onXiaobuStyleOpacityChange: (Int) -> Unit,
    val onXiaobuStyleBlurChange: (Int) -> Unit,
    val onUiScalePercentChange: (Int) -> Unit,
    val onFontSizePercentChange: (Int) -> Unit,
    val onThemeModeChange: (ThemeMode) -> Unit,
    val onAccentColorChange: (AccentColor) -> Unit,
    val onLanguageChange: (AppLanguageMode) -> Unit,
    val onHideModuleFromRecentsChange: (Boolean) -> Unit,
    val onReset: () -> Unit,
    val onRestartScopeApps: (List<String>) -> Unit,
    val onExportLogs: () -> Unit,
    val onCheckForUpdates: () -> Unit,
    val onDismissUpdateResult: () -> Unit,
    val onOpenUpdateRelease: (String) -> Unit,
    val onRequestScopes: (Collection<LsposedScope>, (Boolean) -> Unit) -> Boolean,
    val onRefreshModuleScope: () -> Unit,
)

@Composable
private fun AppRootShell(
    state: DashboardSnapshot,
    moduleActive: Boolean?,
    loadingText: String?,
    updateCheckInProgress: Boolean,
    updateCheckResult: UpdateCheckResult?,
    snackbarState: AppSnackbarState,
    onOpenScopePage: () -> Unit,
    onFeatureEnabledChange: (EnhancementFeature, Boolean) -> Unit,
    onUiScalePercentChange: (Int) -> Unit,
    onFontSizePercentChange: (Int) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentColorChange: (AccentColor) -> Unit,
    onLanguageChange: (AppLanguageMode) -> Unit,
    onHideModuleFromRecentsChange: (Boolean) -> Unit,
    onReset: () -> Unit,
    onRestartScopeApps: (List<String>) -> Unit,
    onExportLogs: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDismissUpdateResult: () -> Unit,
    onOpenUpdateRelease: (String) -> Unit,
    supportedDestinations: Set<FeatureDestination>,
    onOpenFeatureDestination: (FeatureDestination) -> Unit,
) {
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var showResetConfirmation by rememberSaveable { mutableStateOf(false) }
    var showRestartScopeDialog by rememberSaveable { mutableStateOf(false) }
    var restartScopeSelection by remember { mutableStateOf(emptySet<String>()) }
    val context = LocalContext.current
    val featureSearchState = rememberToolbarSearchState()
    val featureSearchQueryState = rememberSaveable { mutableStateOf("") }
    val saveableStateHolder = rememberSaveableStateHolder()
    val rootBackdrop = rememberPageBackdrop()
    val materialBackdrop = rememberMaterialBackdropProvider(rootBackdrop)
    val popupBlur = rememberPopupMaterialBlur(rootBackdrop)
    val bottomInset = rememberFloatingBottomBarHeight()
    val featureSearchActive =
        selectedTab == AppTab.FEATURES && featureSearchState.expanded
    val controlsEnabled = moduleActive == true
    val hasPendingChanges =
        remember(state.settings) {
            state.settings != EnhancementSettings()
        }
    val restartScopeLoader =
        remember(context) {
            ScopeRestartAppLoader(context)
        }
    val restartScopePackages =
        remember(state.scopePackages) {
            state.scopePackages.sorted()
        }
    val restartableScopePackages =
        remember(restartScopePackages) {
            restartScopePackages.filter(ScopeRestartContract::isRestartable)
        }
    val loadedScopeRestartItems by
        produceState<List<ScopeRestartAppItem>?>(
            initialValue = null,
            restartScopeLoader,
            showRestartScopeDialog,
            restartScopePackages,
            state.settings.language,
        ) {
            if (showRestartScopeDialog) {
                value =
                    withContext(Dispatchers.IO) {
                        restartScopeLoader.load(restartScopePackages)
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
                item.packageName in restartScopeSelection
            }
        }
    val restartScopeSelectionCount =
        remember(restartableScopePackages, restartScopeSelection) {
            restartableScopePackages.count { packageName ->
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
        }
    }

    CompositionLocalProvider(
        LocalAppBottomInset provides if (featureSearchActive) 0.dp else bottomInset,
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = COUITheme.colorScheme.backgroundWithCard,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(state = snackbarState.hostState)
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
                        hasPendingChanges = hasPendingChanges,
                        onRequestReset = { showResetConfirmation = true },
                        onRequestRestartScopeApps = {
                            restartScopeSelection = emptySet()
                            showRestartScopeDialog = true
                        },
                        onExportLogs = onExportLogs,
                        visible = !featureSearchActive,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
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
                            val packageName =
                                restartScopeItems
                                    .getOrNull(index)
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
                                    restartableScopePackages.toSet()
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
                                        ScopeRestartContract.normalizeRestartPackages(
                                            restartableScopePackages.filter { packageName ->
                                                packageName in restartScopeSelection
                                            },
                                        )
                                    showRestartScopeDialog = false
                                    restartScopeSelection = emptySet()
                                    if (packages.isNotEmpty()) {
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
                                },
                            ),
                        onDismissRequest = {
                            showRestartScopeDialog = false
                            restartScopeSelection = emptySet()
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
                                    supportedDestinations = supportedDestinations,
                                    onOpenFeatureDestination = { destination ->
                                        exitFeatureSearch()
                                        onOpenFeatureDestination(destination)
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
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
