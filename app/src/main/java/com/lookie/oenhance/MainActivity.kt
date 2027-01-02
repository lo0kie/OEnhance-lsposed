package com.lookie.oenhance

import android.app.ActivityManager
import android.content.res.Configuration
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.lifecycleScope
import com.highcapable.yukihookapi.YukiHook
import com.lookie.oenhance.contract.FeatureDestination
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.contract.SettingsTransferCodec
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.ThemeMode
import com.lookie.oenhance.domain.UpdateCheckFailure
import com.lookie.oenhance.domain.UpdateCheckResult
import com.lookie.oenhance.designsystem.OEnhanceTheme
import com.lookie.oenhance.platform.AndroidFeatureDestinationLauncher
import com.lookie.oenhance.ui.AppNavigation
import com.lookie.oenhance.ui.AppRoute
import com.lookie.oenhance.ui.StartupCheckBlockedDialog
import com.lookie.oenhance.ui.rememberAppSnackbarState
import com.lookie.oenhance.ui.installI18nBridge
import com.lookie.oenhance.ui.toDesignSystemAccentColor
import com.lookie.oenhance.ui.toDesignSystemThemeMode
import io.github.suqi8.coui.kmp.nav.core.rememberNavController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : ComponentActivity() {
    private var logExportController: LogExportController? = null
    private var deferredInitialized = false
    private var pendingResumeRefresh = false
    private val logExportStage = mutableStateOf<LogExportStage?>(null)
    private val logExportProgress = mutableStateOf<LogExportProgress?>(null)
    private val updateCheckRunning = mutableStateOf(false)
    private val updateCheckResult = mutableStateOf<UpdateCheckResult?>(null)
    private val moduleActiveState = mutableStateOf<Boolean?>(null)
    private var pendingInactiveJob: Job? = null
    private val startupExitRequested = AtomicBoolean(false)
    private val saveLogLauncher: ActivityResultLauncher<Intent> =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            logExportController?.handleResult(result.resultCode, result.data)
        }
    private val exportSettingsLauncher: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                writeSettingsBackup(uri)
            } else {
                settingsFeedback?.invoke(I18n.get(Strings.UI_SETTINGS_EXPORT_CANCELLED))
            }
        }
    private val importSettingsLauncher: ActivityResultLauncher<Array<String>> =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                readSettingsBackup(uri)
            } else {
                settingsFeedback?.invoke(I18n.get(Strings.UI_SETTINGS_IMPORT_CANCELLED))
            }
        }
    private var settingsFeedback: ((String) -> Unit)? = null

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle =
                SystemBarStyle.auto(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT,
                ),
            navigationBarStyle =
                SystemBarStyle.auto(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT,
                ),
        )
        window.isStatusBarContrastEnforced = false
        window.isNavigationBarContrastEnforced = false

        val app = application as OEnhanceApplication
        val startupCheckReport = app.startupCheckReport
        OEnhanceLog.i("主界面启动")
        installI18nBridge(this)
        if (!startupCheckReport.passed) {
            setContent {
                OEnhanceTheme {
                    StartupCheckBlockedDialog(
                        report = startupCheckReport,
                        onExit = ::terminateForStartupCheck,
                    )
                }
            }
            return
        }

        val container = app.container
        val featureDestinationLauncher = AndroidFeatureDestinationLauncher(this)
        setContent {
            val navController =
                rememberNavController<AppRoute>(AppRoute.RootShell)
            val snackbarState = rememberAppSnackbarState()
            val coroutineScope = rememberCoroutineScope()
            var supportedExternalDestinations by remember {
                mutableStateOf(emptySet<FeatureDestination>())
            }
            LaunchedEffect(Unit) {
                withFrameNanos { }
                val initializedNow =
                    container.initializeAfterFirstFrame()
                supportedExternalDestinations =
                    withContext(Dispatchers.IO) {
                        featureDestinationLauncher.supportedDestinations()
                    }
                deferredInitialized = true
                observeModuleState()
                if (pendingResumeRefresh) {
                    pendingResumeRefresh = false
                    if (!initializedNow) {
                        refreshAfterResume()
                    }
                }
            }
            val showMessage: (String) -> Unit = { message ->
                coroutineScope.launch {
                    snackbarState.showMessage(message)
                }
            }
            val checkForUpdates: () -> Unit = {
                if (!updateCheckRunning.value) {
                    updateCheckRunning.value = true
                    updateCheckResult.value = null
                    coroutineScope.launch {
                        try {
                            updateCheckResult.value =
                                container.checkForUpdateUseCase.check()
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Throwable) {
                            OEnhanceLog.e("检查更新发生未处理异常", error)
                            updateCheckResult.value =
                                UpdateCheckResult.Failed(UpdateCheckFailure.UNKNOWN)
                        } finally {
                            updateCheckRunning.value = false
                        }
                    }
                }
            }
            val moduleActive = moduleActiveState.value
            val dashboardFlow =
                remember(container) {
                    container.dashboardUseCase.observe()
                }
            val initialDashboard =
                remember(container) {
                    container.dashboardUseCase.current()
                }
            val state by dashboardFlow.collectAsState(initial = initialDashboard)
            LaunchedEffect(
                state.settings.statusBarIconSortEnabled,
                state.settings.statusBarIconOnlyVisibleEnabled,
            ) {
                if (state.settings.statusBarIconSortEnabled) {
                    container.statusBarVisibleIconsClient.refresh()
                }
            }
            LaunchedEffect(state.settings.hideModuleFromRecentsEnabled) {
                withFrameNanos { }
                applyRecentsVisibility(
                    hideFromRecents = state.settings.hideModuleFromRecentsEnabled,
                )
            }
            val systemDark =
                (LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
            val dark =
                when (state.settings.themeMode) {
                    ThemeMode.SYSTEM -> systemDark
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }
            LaunchedEffect(dark) {
                val barStyle =
                    SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    ) { dark }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }
            OEnhanceTheme(
                uiScalePercent = state.settings.uiScalePercent,
                fontSizePercent = state.settings.fontSizePercent,
                themeMode = state.settings.themeMode.toDesignSystemThemeMode(),
                accentColor = state.settings.accentColor.toDesignSystemAccentColor(),
            ) {
                AppNavigation(
                    navController = navController,
                    state = state,
                    statusBarVisibleIconSlots = container.dashboardUseCase.statusBarVisibleIconSlots,
                    moduleActive = moduleActive,
                    loadingText =
                        when (logExportStage.value) {
                            LogExportStage.COLLECTING -> {
                                val progress = logExportProgress.value
                                I18n.format(
                                    Strings.UI_LOG_EXPORT_COLLECTING,
                                    "completed" to (progress?.completed ?: 0).toString(),
                                    "total" to (progress?.total ?: 0).toString(),
                                )
                            }
                            LogExportStage.WRITING -> I18n.get(Strings.UI_LOG_EXPORT_WRITING)
                            null -> null
                        },
                    updateCheckInProgress = updateCheckRunning.value,
                    updateCheckResult = updateCheckResult.value,
                    snackbarState = snackbarState,
                    supportedExternalDestinations = supportedExternalDestinations,
                    onOpenExternalDestination = { destination ->
                        if (!featureDestinationLauncher.open(destination)) {
                            showMessage(
                                I18n.get(Strings.UI_FEATURE_DESTINATION_UNAVAILABLE),
                            )
                        }
                    },
                    onFeatureEnabledChange = container.dashboardUseCase::setFeatureEnabled,
                    onHideCarrierSurfacesChange =
                        container.dashboardUseCase::setHideCarrierSurfaces,
                    onHideDataActivityIndicatorTargetsChange =
                        container.dashboardUseCase::setHideDataActivityIndicatorTargets,
                    onHideDesktopTextTargetsChange =
                        container.dashboardUseCase::setHideDesktopTextTargets,
                    onHideNotificationTargetsChange =
                        container.dashboardUseCase::setHideNotificationTargets,
                    onRemoveCountdownTargetsChange =
                        container.dashboardUseCase::setRemoveCountdownTargets,
                    onStatusBarIconOrderChange =
                        container.dashboardUseCase::setStatusBarIconOrder,
                    onStatusBarIconOnlyVisibleChange =
                        container.dashboardUseCase::setStatusBarIconOnlyVisibleEnabled,
                    onStatusBarIconHiddenChange =
                        container.dashboardUseCase::setStatusBarIconHidden,
                    onCorePatchOptionChange = container.dashboardUseCase::setCorePatchOption,
                    onXiaobuSmartCornersChange =
                        container.dashboardUseCase::setXiaobuSmartCornersEnabled,
                    onXiaobuCustomStyleChange =
                        container.dashboardUseCase::setXiaobuCustomStyleEnabled,
                    onXiaobuStyleOpacityChange =
                        container.dashboardUseCase::setXiaobuStyleOpacityPercent,
                    onXiaobuStyleBlurChange =
                        container.dashboardUseCase::setXiaobuStyleBlurRadiusPx,
                    onXiaobuFontWeightModeChange =
                        container.dashboardUseCase::setXiaobuFontWeightMode,
                    onXiaobuFontWeightChange =
                        container.dashboardUseCase::setXiaobuFontWeight,
                    onUiScalePercentChange = container.dashboardUseCase::setUiScalePercent,
                    onFontSizePercentChange = container.dashboardUseCase::setFontSizePercent,
                    onThemeModeChange = container.dashboardUseCase::setThemeMode,
                    onAccentColorChange = container.dashboardUseCase::setAccentColor,
                    onLanguageChange = container.dashboardUseCase::setLanguage,
                    onHideModuleFromRecentsChange =
                        container.dashboardUseCase::setHideModuleFromRecentsEnabled,
                    onHideModuleLauncherIconChange =
                        container.dashboardUseCase::setHideModuleLauncherIconEnabled,
                    onUseFloatingBottomBarChange =
                        container.dashboardUseCase::setUseFloatingBottomBarEnabled,
                    onVerboseLogEnabledChange =
                        container.dashboardUseCase::setVerboseLogEnabled,
                    onNetworkSpeedIntervalChange =
                        container.dashboardUseCase::setNetworkSpeedRefreshIntervalMs,
                    onFluidCloudAutoHideSecondsChange =
                        container.dashboardUseCase::setFluidCloudAutoHideSeconds,
                    onNotificationCenterDateFormatChange =
                        container.dashboardUseCase::setNotificationCenterDateFormat,
                    onAppSelectionsChange = container.dashboardUseCase::setAppSelections,
                    onAppSelectionModeChange = container.dashboardUseCase::setAppSelectionMode,
                    onReset = container.dashboardUseCase::reset,
                    onRestartScopeApps = { packageNames ->
                        showMessage(restartScopeApps(packageNames))
                    },
                    onExportLogs = {
                        exportLogs(showMessage)
                    },
                    onExportSettings = { exportSettings(showMessage) },
                    onImportSettings = { importSettings(showMessage) },
                    onCheckForUpdates = checkForUpdates,
                    onDismissUpdateResult = {
                        updateCheckResult.value = null
                    },
                    onOpenUpdateRelease = { url ->
                        runCatching {
                                startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(url),
                                    ),
                                )
                            }
                            .onFailure { error ->
                                OEnhanceLog.w("打开更新页面失败", error)
                                showMessage(I18n.get(Strings.UI_UPDATE_OPEN_FAILED))
                            }
                    },
                    onRequestScopes = { scopes, onResult ->
                        container.dashboardUseCase.requestScopes(
                            scopes = scopes,
                            onResult = { success ->
                                showMessage(
                                    I18n.get(
                                        if (success) {
                                            Strings.UI_SCOPE_REQUEST_SUCCESS
                                        } else {
                                            Strings.UI_SCOPE_REQUEST_FAILED
                                        },
                                    ),
                                )
                                onResult(success)
                            },
                        )
                    },
                    onRefreshModuleScope = container.dashboardUseCase::refreshModuleScope,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val app = application as OEnhanceApplication
        if (!app.startupCheckReport.passed) return
        if (!deferredInitialized) {
            pendingResumeRefresh = true
            return
        }
        refreshAfterResume()
    }

    private fun refreshAfterResume() {
        val container = (application as OEnhanceApplication).container
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                container.dashboardUseCase.refreshModuleScope()
                container.statusBarVisibleIconsClient.refresh()
            }
        }
    }

    private fun restartScopeApps(packageNames: List<String>): String {
        val container = (application as OEnhanceApplication).container
        val message =
            if (container.scopeRestartController.restart(packageNames)) {
                Strings.UI_RESTART_SCOPE_APPS_SENT
            } else {
                Strings.UI_RESTART_SCOPE_APPS_FAILED
            }
        return I18n.get(message)
    }

    private fun terminateForStartupCheck() {
        if (!startupExitRequested.compareAndSet(false, true)) return
        OEnhanceLog.w("启动自检未通过，用户选择退出应用")
        finishAndRemoveTask()
        android.os.Process.killProcess(android.os.Process.myPid())
    }

    private fun applyRecentsVisibility(hideFromRecents: Boolean) {
        runCatching {
            val tasks = getSystemService(ActivityManager::class.java).appTasks
            tasks.forEach { task ->
                task.setExcludeFromRecents(hideFromRecents)
            }
            OEnhanceLog.i(
                "最近任务可见性已更新：excluded=$hideFromRecents, tasks=${tasks.size}",
            )
        }.onFailure { error ->
            OEnhanceLog.w("更新最近任务可见性失败", error)
        }
    }

    private fun exportLogs(onMessage: (String) -> Unit) {
        if (logExportController != null) {
            onMessage(I18n.get(Strings.UI_LOG_EXPORT_IN_PROGRESS))
            return
        }
        logExportController =
            LogExportController(
                activity = this,
                logChannelClient = (application as OEnhanceApplication).container.logChannelClient,
                runtimeInfo = {
                    (application as OEnhanceApplication).container.moduleRuntimeSource.read()
                },
                onStageChanged = { stage ->
                    logExportStage.value = stage
                    if (stage != LogExportStage.COLLECTING) {
                        logExportProgress.value = null
                    }
                },
                onCollectionProgress = { logExportProgress.value = it },
                onResult = { message ->
                    logExportStage.value = null
                    logExportProgress.value = null
                    logExportController = null
                    onMessage(message)
                },
            )
        logExportController?.export(saveLogLauncher)
    }

    private fun exportSettings(onMessage: (String) -> Unit) {
        settingsFeedback = onMessage
        runCatching {
                exportSettingsLauncher.launch(
                    "oenhance-settings-" +
                        java.time.LocalDateTime.now().format(
                            java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"),
                        ) +
                        ".json",
                )
            }
            .onFailure { error ->
                OEnhanceLog.w("拉起设置导出选择器失败", error)
                onMessage(I18n.get(Strings.UI_SETTINGS_EXPORT_FAILED))
            }
    }

    private fun writeSettingsBackup(uri: Uri) {
        val result =
            runCatching {
                val settings =
                    (application as OEnhanceApplication).container.dashboardUseCase
                        .current()
                        .settings
                val text = SettingsTransferCodec.encode(settings)
                contentResolver.openOutputStream(uri, "wt")?.use { stream ->
                    stream.write(text.toByteArray(Charsets.UTF_8))
                } ?: error("无法打开设置导出文件")
            }
        if (result.isSuccess) {
            settingsFeedback?.invoke(I18n.get(Strings.UI_SETTINGS_EXPORT_SUCCESS))
        } else {
            OEnhanceLog.w("导出设置失败", result.exceptionOrNull())
            settingsFeedback?.invoke(I18n.get(Strings.UI_SETTINGS_EXPORT_FAILED))
        }
    }

    private fun importSettings(onMessage: (String) -> Unit) {
        settingsFeedback = onMessage
        runCatching {
                importSettingsLauncher.launch(
                    arrayOf("application/json", "text/plain", "application/octet-stream"),
                )
            }
            .onFailure { error ->
                OEnhanceLog.w("拉起设置导入选择器失败", error)
                onMessage(I18n.get(Strings.UI_SETTINGS_IMPORT_FAILED))
            }
    }

    private fun readSettingsBackup(uri: Uri) {
        val result =
            runCatching {
                val text =
                    contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("无法打开设置导入文件")
                SettingsTransferCodec.decode(text).getOrThrow()
            }
        result
            .onSuccess { settings ->
                (application as OEnhanceApplication).container.dashboardUseCase
                    .importSettings(settings)
                settingsFeedback?.invoke(I18n.get(Strings.UI_SETTINGS_IMPORT_SUCCESS))
            }
            .onFailure { error ->
                OEnhanceLog.w("导入设置失败", error)
                settingsFeedback?.invoke(I18n.get(Strings.UI_SETTINGS_IMPORT_FAILED))
            }
    }

    private fun observeModuleState() {
        runCatching {
                YukiHook.Status.observeFrameworkService(lifecycle) { available ->
                    updateModuleState(available)
                }
            }
            .onFailure { OEnhanceLog.w("注册 YukiHook 模块状态监听失败", it) }
    }

    private fun updateModuleState(available: Boolean) {
        val container = (application as OEnhanceApplication).container
        if (available) {
            pendingInactiveJob?.cancel()
            pendingInactiveJob = null
            if (moduleActiveState.value != true) {
                OEnhanceLog.i("YukiHook 模块服务已连接")
            }
            moduleActiveState.value = true
            lifecycleScope.launch {
                withContext(Dispatchers.IO) {
                    container.logChannelClient.refreshVersionChecks()
                    container.dashboardUseCase.refreshModuleRuntime()
                    container.dashboardUseCase.refreshModuleScope()
                }
            }
            return
        }
        moduleActiveState.value = null
        pendingInactiveJob?.cancel()
        pendingInactiveJob =
            lifecycleScope.launch {
                delay(MODULE_SERVICE_CONNECT_GRACE_MILLIS)
                moduleActiveState.value = false
                withContext(Dispatchers.IO) {
                    container.dashboardUseCase.refreshModuleRuntime()
                }
                OEnhanceLog.w("YukiHook 模块服务未连接")
            }
    }

    private companion object {
        const val MODULE_SERVICE_CONNECT_GRACE_MILLIS = 600L
    }
}
