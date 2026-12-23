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

    val dashboardUseCase =
        DashboardUseCase(
            settingsRepository = settingsRepository,
            platformInspector = AndroidPlatformInspector(applicationContext),
            moduleScopeSource = YukiHookModuleScopeSource(),
        ).also { OEnhanceLog.i("依赖容器初始化完成") }
}
