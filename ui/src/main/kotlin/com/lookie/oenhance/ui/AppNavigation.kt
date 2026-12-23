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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.lookie.oenhance.contract.AccentColor
import com.lookie.oenhance.contract.AppLanguageMode
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.DashboardSnapshot
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.contract.ThemeMode
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.rememberToolbarSearchState
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.LocalPanelMaterialBlur
import io.github.suqi8.coui.kmp.effect.LocalPopupMaterialBlur
import io.github.suqi8.coui.kmp.nav.core.NavController
import io.github.suqi8.coui.kmp.nav.core.NavDisplay
import io.github.suqi8.coui.kmp.nav.core.NavEntryBuilder
import io.github.suqi8.coui.kmp.theme.COUITheme

@Composable
fun AppNavigation(
    navController: NavController,
    state: DashboardSnapshot,
    moduleActive: Boolean?,
    loadingText: String?,
    onFeatureEnabledChange: (EnhancementFeature, Boolean) -> Unit,
    onCorePatchOptionChange: (CorePatchOption, Boolean) -> Unit,
    onXiaobuSmartCornersChange: (Boolean) -> Unit,
    onXiaobuCustomStyleChange: (Boolean) -> Unit,
    onXiaobuStyleOpacityChange: (Int) -> Unit,
    onXiaobuStyleBlurChange: (Int) -> Unit,
    onUiScalePercentChange: (Int) -> Unit,
    onFontSizePercentChange: (Int) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentColorChange: (AccentColor) -> Unit,
    onLanguageChange: (AppLanguageMode) -> Unit,
    onReset: () -> Unit,
    onRestartScopeApps: () -> Unit,
    onExportLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val parameters =
        rememberUpdatedState(
            AppRootParameters(
                state = state,
                moduleActive = moduleActive,
                loadingText = loadingText,
                onFeatureEnabledChange = onFeatureEnabledChange,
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
                onReset = onReset,
                onRestartScopeApps = onRestartScopeApps,
                onExportLogs = onExportLogs,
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
                        onFeatureEnabledChange = current.onFeatureEnabledChange,
                        onUiScalePercentChange = current.onUiScalePercentChange,
                        onFontSizePercentChange = current.onFontSizePercentChange,
                        onThemeModeChange = current.onThemeModeChange,
                        onAccentColorChange = current.onAccentColorChange,
                        onLanguageChange = current.onLanguageChange,
                        onReset = current.onReset,
                        onRestartScopeApps = current.onRestartScopeApps,
                        onExportLogs = current.onExportLogs,
                        onOpenCorePatch = {
                            navController.push(AppRoute.CorePatch)
                        },
                        onOpenXiaobuMaterial = {
                            navController.push(AppRoute.XiaobuMaterial)
                        },
                    )
                }
                entry<AppRoute.CorePatch> {
                    val current = parameters.value
                    CorePatchScreen(
                        state = current.state,
                        moduleActive = current.moduleActive,
                        onOptionChange = current.onCorePatchOptionChange,
                        onBack = { navController.pop() },
                    )
                }
                entry<AppRoute.XiaobuMaterial> {
                    val current = parameters.value
                    XiaobuMaterialScreen(
                        state = current.state,
                        moduleActive = current.moduleActive,
                        onEnabledChange = { enabled ->
                            current.onFeatureEnabledChange(
                                EnhancementFeature.XIAOBU_MATERIAL,
                                enabled,
                            )
                        },
                        onSmartCornersChange =
                            current.onXiaobuSmartCornersChange,
                        onCustomStyleChange =
                            current.onXiaobuCustomStyleChange,
                        onStyleOpacityChange =
                            current.onXiaobuStyleOpacityChange,
                        onStyleBlurChange = current.onXiaobuStyleBlurChange,
                        onBack = { navController.pop() },
                    )
                }
            }
        }

    NavDisplay(
        navController = navController,
        modifier = modifier.fillMaxSize(),
        onBack = { navController.pop() },
        content = routes,
    )
}

private data class AppRootParameters(
    val state: DashboardSnapshot,
    val moduleActive: Boolean?,
    val loadingText: String?,
    val onFeatureEnabledChange: (EnhancementFeature, Boolean) -> Unit,
    val onCorePatchOptionChange: (CorePatchOption, Boolean) -> Unit,
    val onXiaobuSmartCornersChange: (Boolean) -> Unit,
    val onXiaobuCustomStyleChange: (Boolean) -> Unit,
    val onXiaobuStyleOpacityChange: (Int) -> Unit,
    val onXiaobuStyleBlurChange: (Int) -> Unit,
    val onUiScalePercentChange: (Int) -> Unit,
    val onFontSizePercentChange: (Int) -> Unit,
    val onThemeModeChange: (ThemeMode) -> Unit,
    val onAccentColorChange: (AccentColor) -> Unit,
    val onLanguageChange: (AppLanguageMode) -> Unit,
    val onReset: () -> Unit,
    val onRestartScopeApps: () -> Unit,
    val onExportLogs: () -> Unit,
)

@Composable
private fun AppRootShell(
    state: DashboardSnapshot,
    moduleActive: Boolean?,
    loadingText: String?,
    onFeatureEnabledChange: (EnhancementFeature, Boolean) -> Unit,
    onUiScalePercentChange: (Int) -> Unit,
    onFontSizePercentChange: (Int) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentColorChange: (AccentColor) -> Unit,
    onLanguageChange: (AppLanguageMode) -> Unit,
    onReset: () -> Unit,
    onRestartScopeApps: () -> Unit,
    onExportLogs: () -> Unit,
    onOpenCorePatch: () -> Unit,
    onOpenXiaobuMaterial: () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var showResetConfirmation by rememberSaveable { mutableStateOf(false) }
    var showRestartScopeConfirmation by rememberSaveable { mutableStateOf(false) }
    val featureSearchState = rememberToolbarSearchState()
    var featureSearchQuery by rememberSaveable { mutableStateOf("") }
    val saveableStateHolder = rememberSaveableStateHolder()
    val rootBackdrop = rememberPageBackdrop()
    val materialBackdrop = rememberMaterialBackdropProvider(rootBackdrop)
    val popupBlur = rememberPopupMaterialBlur(rootBackdrop)
    val bottomInset = rememberFloatingBottomBarHeight()
    val controlsEnabled = moduleActive == true
    val hasPendingChanges = state.settings != EnhancementSettings()
    val exitFeatureSearch = {
        featureSearchQuery = ""
        featureSearchState.collapse()
    }

    LaunchedEffect(selectedTab, moduleActive) {
        if (!controlsEnabled || selectedTab != AppTab.FEATURES) {
            showResetConfirmation = false
            showRestartScopeConfirmation = false
        }
    }

    CompositionLocalProvider(LocalAppBottomInset provides bottomInset) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = COUITheme.colorScheme.backgroundWithCard,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                CompositionLocalProvider(
                    LocalMaterialBackdrop provides materialBackdrop,
                    LocalPopupMaterialBlur provides popupBlur,
                    LocalPanelMaterialBlur provides popupBlur,
                ) {
                    AppBottomBar(
                        selectedTab = selectedTab,
                        onTabSelected = { tab ->
                            if (tab != selectedTab) {
                                exitFeatureSearch()
                            }
                            selectedTab = tab
                        },
                        moduleActive = moduleActive,
                        hasPendingChanges = hasPendingChanges,
                        onRequestReset = { showResetConfirmation = true },
                        onRequestRestartScopeApps = {
                            showRestartScopeConfirmation = true
                        },
                        onExportLogs = onExportLogs,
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
                    ConfirmationDialog(
                        show = showRestartScopeConfirmation,
                        title = I18n.get(Strings.UI_RESTART_SCOPE_CONFIRM_TITLE),
                        summary = I18n.get(Strings.UI_RESTART_SCOPE_CONFIRM_SUMMARY),
                        confirmText = I18n.get(Strings.UI_RESTART_SCOPE_CONFIRM_ACTION),
                        destructive = false,
                        onDismissRequest = { showRestartScopeConfirmation = false },
                        onConfirm = {
                            showRestartScopeConfirmation = false
                            onRestartScopeApps()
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
                                    query = featureSearchQuery,
                                    onQueryChange = { featureSearchQuery = it },
                                    onFeatureEnabledChange = onFeatureEnabledChange,
                                    onOpenCorePatch = {
                                        exitFeatureSearch()
                                        onOpenCorePatch()
                                    },
                                    onOpenXiaobuMaterial = {
                                        exitFeatureSearch()
                                        onOpenXiaobuMaterial()
                                    },
                                )
                            }
                            AppTab.HOME -> {
                                HomeScreen(
                                    state = state,
                                    moduleActive = moduleActive,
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
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
