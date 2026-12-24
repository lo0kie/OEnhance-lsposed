package com.lookie.oenhance

import android.content.Context
import com.lookie.oenhance.data.SharedPreferencesSettingsRepository
import com.lookie.oenhance.domain.DashboardUseCase
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.platform.AndroidPlatformInspector

class AppContainer(context: Context) {
    private val applicationContext = context.applicationContext
    private val settingsPublisher = YukiHookRemoteSettingsPublisher(applicationContext)
    private val settingsRepository =
        SharedPreferencesSettingsRepository(applicationContext, settingsPublisher)

    val scopeRestartController = ScopeRestartController(applicationContext)
    internal val logChannelClient = YukiHookLogChannelClient(applicationContext)
    internal val statusBarVisibleIconsClient =
        YukiHookStatusBarVisibleIconsClient(applicationContext)
    val moduleRuntimeSource =
        YukiHookModuleRuntimeSource(logChannelClient::mismatchedPackages)
    private val moduleScopeManager = YukiHookModuleScopeManager()

    val dashboardUseCase =
        DashboardUseCase(
            settingsRepository = settingsRepository,
            platformInspector = AndroidPlatformInspector(applicationContext),
            moduleScopeSource = YukiHookModuleScopeSource(),
            moduleScopeManager = moduleScopeManager,
            moduleRuntimeSource = moduleRuntimeSource,
            statusBarVisibleIconsSource = statusBarVisibleIconsClient,
        ).also { OEnhanceLog.i("依赖容器初始化完成") }

    init {
        logChannelClient.onVersionStateChanged = dashboardUseCase::refreshModuleRuntime
    }
}
