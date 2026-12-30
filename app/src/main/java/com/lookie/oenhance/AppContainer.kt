package com.lookie.oenhance

import android.content.Context
import com.lookie.oenhance.data.GitHubUpdateSource
import com.lookie.oenhance.data.SharedPreferencesSettingsRepository
import com.lookie.oenhance.domain.CheckForUpdateUseCase
import com.lookie.oenhance.domain.DashboardUseCase
import com.lookie.oenhance.domain.SettingsPublisher
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.platform.AndroidPlatformInspector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

class AppContainer(context: Context) {
    private val applicationContext = context.applicationContext
    private val settingsPublisher by lazy {
        YukiHookRemoteSettingsPublisher(applicationContext)
    }
    private val settingsRepository =
        SharedPreferencesSettingsRepository(
            applicationContext,
            SettingsPublisher { settings -> settingsPublisher.publish(settings) },
        )

    private val moduleScopeSource = YukiHookModuleScopeSource()
    val scopeRestartController =
        ScopeRestartController(applicationContext, moduleScopeSource)
    internal val logChannelClient = YukiHookLogChannelClient(applicationContext)
    internal val statusBarVisibleIconsClient =
        YukiHookStatusBarVisibleIconsClient(applicationContext)
    val moduleRuntimeSource =
        YukiHookModuleRuntimeSource(logChannelClient::mismatchedPackages)
    private val moduleScopeManager = YukiHookModuleScopeManager()
    private val deferredInitializationStarted = AtomicBoolean(false)

    val dashboardUseCase =
        DashboardUseCase(
            settingsRepository = settingsRepository,
            platformInspector = AndroidPlatformInspector(applicationContext),
            moduleScopeSource = moduleScopeSource,
            moduleScopeManager = moduleScopeManager,
            moduleRuntimeSource = moduleRuntimeSource,
            statusBarVisibleIconsSource = statusBarVisibleIconsClient,
        )

    val checkForUpdateUseCase =
        CheckForUpdateUseCase(
            updateSource = GitHubUpdateSource(),
            currentVersionCode = BuildConfig.VERSION_CODE.toLong(),
            currentVersionName = BuildConfig.VERSION_NAME,
        )

    init {
        logChannelClient.onVersionStateChanged = dashboardUseCase::refreshModuleRuntime
    }

    suspend fun initializeAfterFirstFrame(): Boolean =
        withContext(Dispatchers.IO) {
            if (!deferredInitializationStarted.compareAndSet(false, true)) {
                return@withContext false
            }
            OEnhanceLog.i("首帧后延迟初始化开始")
            runDeferred("配置同步") { settingsRepository.syncInitialState() }
            runDeferred("日志通道注册") { logChannelClient.initialize() }
            runDeferred("状态栏图标通道注册") { statusBarVisibleIconsClient.initialize() }
            runDeferred("设备环境探测") { dashboardUseCase.refreshPlatform() }
            runDeferred("模块运行环境读取") { dashboardUseCase.refreshModuleRuntime() }
            runDeferred("模块作用域读取") { dashboardUseCase.refreshModuleScope() }
            OEnhanceLog.i("首帧后延迟初始化完成")
            true
        }

    private inline fun runDeferred(
        name: String,
        block: () -> Unit,
    ) {
        runCatching(block).onFailure { error ->
            OEnhanceLog.w("首帧后延迟初始化失败：$name", error)
        }
    }
}
