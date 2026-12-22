package com.lookie.oenhance.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lookie.oenhance.contract.AccentColor
import com.lookie.oenhance.contract.AppLanguageMode
import com.lookie.oenhance.contract.DashboardSnapshot
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.ThemeMode
import io.github.suqi8.coui.kmp.nav.core.NavController
import io.github.suqi8.coui.kmp.nav.core.NavDisplay

@Composable
fun AppNavigation(
    navController: NavController,
    state: DashboardSnapshot,
    moduleActive: Boolean?,
    onFeatureEnabledChange: (EnhancementFeature, Boolean) -> Unit,
    onUiScalePercentChange: (Int) -> Unit,
    onFontSizePercentChange: (Int) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentColorChange: (AccentColor) -> Unit,
    onLanguageChange: (AppLanguageMode) -> Unit,
    onReset: () -> Unit,
    onHotReloadModule: () -> Unit,
    onExportLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavDisplay(
        navController = navController,
        modifier = modifier.fillMaxSize(),
        onBack = { navController.pop() },
    ) {
        this@NavDisplay.entry<AppRoute.Dashboard> {
            DashboardScreen(
                state = state,
                moduleActive = moduleActive,
                onFeatureEnabledChange = onFeatureEnabledChange,
                onOpenSettings = { navController.push(AppRoute.Settings) },
                onReset = onReset,
                onHotReloadModule = onHotReloadModule,
                onExportLogs = onExportLogs,
            )
        }
        this@NavDisplay.entry<AppRoute.Settings> {
            SettingsScreen(
                state = state,
                onBack = { navController.pop() },
                onUiScalePercentChange = onUiScalePercentChange,
                onFontSizePercentChange = onFontSizePercentChange,
                onThemeModeChange = onThemeModeChange,
                onAccentColorChange = onAccentColorChange,
                onLanguageChange = onLanguageChange,
            )
        }
    }
}
