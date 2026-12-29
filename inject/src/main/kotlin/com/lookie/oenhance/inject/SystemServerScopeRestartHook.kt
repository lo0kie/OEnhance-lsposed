package com.lookie.oenhance.inject

import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.os.Process
import android.os.SystemClock
import com.lookie.oenhance.contract.MODULE_PACKAGE
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.ScopeRestartContract
import com.lookie.oenhance.contract.SYSTEM_FRAMEWORK_SCOPE
import java.io.File
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

internal class SystemServerScopeRestartHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(alwaysActive = true)
    private val worker =
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "OEnhanceScopeRestart").apply { isDaemon = true }
        }
    private val requestPending = AtomicBoolean(false)
    private val moduleUids = ConcurrentHashMap<Int, CachedUid>()
    private val lastRejectedLogAt = AtomicLong(Long.MIN_VALUE)
    private var systemLoader: ClassLoader? = null
    private var forceStopPackage: Method? = null

    override fun onHookHost() {
        own(worker) { executor -> executor.shutdownNow() }
        val loader = hostLoader
        val activityManagerClass =
            runCatching { loader.loadClass(ACTIVITY_MANAGER_SERVICE) }
                .onFailure { OEnhanceLog.e("未找到 ActivityManagerService", it) }
                .getOrNull()
                ?: return
        val forceStop =
            HostReflection.findMethod(
                activityManagerClass,
                METHOD_FORCE_STOP,
                parameterCount = 2,
            ) { method ->
                method.parameterTypes[0] == String::class.java &&
                    method.parameterTypes[1] == Int::class.javaPrimitiveType
            }
        if (forceStop == null) {
            OEnhanceLog.w("ActivityManagerService 缺少 forceStopPackage(String, int) 入口")
            return
        }
        val broadcastMethods = findBroadcastMethods(activityManagerClass)
        if (broadcastMethods.isEmpty()) return

        systemLoader = loader
        forceStopPackage = forceStop
        broadcastMethods.forEach { method ->
            hookMethod(method).intercept { param ->
                try {
                    val command = findCommand(param.args)
                    if (command != null) {
                        handleCommand(command, param.instanceOrNull<Any>())
                    }
                } catch (error: Throwable) {
                    OEnhanceLog.e("检查作用域应用重启指令失败，保持原生广播", error)
                }
                param.callOriginal()
            }
        }
        OEnhanceLog.i(
            "作用域应用重启 Hook 安装完成：${broadcastMethods.joinToString { it.name }}",
        )
    }

    private fun findBroadcastMethods(activityManagerClass: Class<*>): List<Method> {
        val declared =
            runCatching { activityManagerClass.declaredMethods.toList() }
                .onFailure { OEnhanceLog.e("读取 ActivityManagerService 方法表失败", it) }
                .getOrNull()
                ?: return emptyList()
        val candidates =
            declared.filter { method ->
                !method.isSynthetic && !method.isBridge && method.name in BROADCAST_ENTRY_NAMES
            }
        val selectedName =
            BROADCAST_ENTRY_NAMES.firstOrNull { name ->
                candidates.any { method -> method.name == name }
            }
        if (selectedName == null) {
            val nearby =
                declared
                    .map { method -> method.name }
                    .filter { name -> name.contains("broadcastIntent") }
                    .distinct()
            OEnhanceLog.w(
                "ActivityManagerService 缺少 ${BROADCAST_ENTRY_NAMES.joinToString("/")} 入口" +
                    "（同族方法：${nearby.joinToString().ifEmpty { "无" }}）",
            )
            return emptyList()
        }
        return candidates
            .filter { method -> method.name == selectedName }
            .sortedBy { method -> method.toGenericString() }
            .also { methods ->
                OEnhanceLog.w(
                    "作用域应用重启广播入口：挂 $selectedName（${methods.size} 个重载；" +
                        "逐个重载均挂，handleCommand 的 requestPending 去重）",
                )
            }
    }

    private fun findCommand(args: Array<Any?>): Intent? {
        for (arg in args) {
            if (arg is Intent && arg.action == ScopeRestartContract.ACTION_RESTART_SCOPE_APPS) {
                return arg
            }
        }
        return null
    }

    private fun handleCommand(
        command: Intent,
        activityManager: Any?,
    ) {
        if (command.getPackage() != MODULE_PACKAGE) return

        val callingUid = Binder.getCallingUid()
        val userId = callingUid / UID_PER_USER
        val loader = systemLoader ?: return
        val expectedUid = moduleUid(loader, userId)
        if (expectedUid <= 0 || callingUid != expectedUid) {
            logRejectedSource(callingUid, expectedUid, userId)
            return
        }
        val manager = activityManager ?: run {
            OEnhanceLog.w("作用域应用重启指令缺少 ActivityManagerService 实例")
            return
        }
        val forceStop = forceStopPackage ?: return
        val packages =
            command
                .getStringArrayListExtra(ScopeRestartContract.EXTRA_SCOPE_PACKAGES)
                ?.let(ScopeRestartContract::normalizeRestartPackages)
                .orEmpty()
        if (packages.isEmpty()) {
            OEnhanceLog.w("忽略没有有效目标包的作用域应用重启指令")
            return
        }
        if (!requestPending.compareAndSet(false, true)) {
            OEnhanceLog.w("已有作用域应用重启任务在执行，忽略重复指令")
            return
        }
        try {
            worker.execute { restartScopeApps(manager, forceStop, loader, userId, packages) }
        } catch (error: Throwable) {
            requestPending.set(false)
            OEnhanceLog.e("提交作用域应用重启任务失败", error)
        }
    }

    private fun moduleUid(
        loader: ClassLoader,
        userId: Int,
    ): Int {
        val now = SystemClock.elapsedRealtime()
        val cached = moduleUids[userId]
        val ttl =
            if (cached != null && cached.uid > 0) {
                MODULE_UID_TTL_MS
            } else {
                MODULE_UID_RETRY_TTL_MS
            }
        if (cached != null && now >= cached.resolvedAt && now - cached.resolvedAt < ttl) {
            return cached.uid
        }
        val uid = resolvePackageUid(loader, MODULE_PACKAGE, userId)
        moduleUids[userId] = CachedUid(uid, now)
        return uid
    }

    private fun logRejectedSource(
        callingUid: Int,
        expectedUid: Int,
        userId: Int,
    ) {
        val now = SystemClock.elapsedRealtime()
        val previous = lastRejectedLogAt.get()
        if (
            previous != Long.MIN_VALUE &&
            now >= previous &&
            now - previous < REJECTED_LOG_INTERVAL_MS
        ) {
            return
        }
        if (lastRejectedLogAt.compareAndSet(previous, now)) {
            OEnhanceLog.w(
                "忽略来源不符的作用域应用重启指令：callingUid=$callingUid, " +
                    "expectedUid=$expectedUid, user=$userId（后续同类日志限流）",
            )
        }
    }

    private fun resolvePackageUid(
        loader: ClassLoader,
        packageName: String,
        userId: Int,
    ): Int {
        val token = Binder.clearCallingIdentity()
        return try {
            val binder =
                loader
                    .loadClass(SERVICE_MANAGER)
                    .getMethod(METHOD_GET_SERVICE, String::class.java)
                    .invoke(null, PACKAGE_SERVICE) as? IBinder
                    ?: run {
                        OEnhanceLog.w("取不到 package 服务，无法校验重启指令来源")
                        return -1
                    }
            val stub = loader.loadClass(PACKAGE_MANAGER_INTERFACE + "\$Stub")
            val packageManager =
                stub
                    .getMethod(METHOD_AS_INTERFACE, IBinder::class.java)
                    .invoke(null, binder)
                    ?: run {
                        OEnhanceLog.w("package 服务代理创建失败，无法校验重启指令来源")
                        return -1
                    }
            val method =
                loader
                    .loadClass(PACKAGE_MANAGER_INTERFACE)
                    .getMethod(
                        METHOD_GET_PACKAGE_UID,
                        String::class.java,
                        Long::class.javaPrimitiveType,
                        Int::class.javaPrimitiveType,
                    )
            (method.invoke(packageManager, packageName, 0L, userId) as? Int) ?: -1
        } catch (error: Throwable) {
            OEnhanceLog.w("解析 $packageName UID 失败（user=$userId）", error)
            -1
        } finally {
            Binder.restoreCallingIdentity(token)
        }
    }

    private fun restartScopeApps(
        activityManager: Any,
        forceStop: Method,
        loader: ClassLoader,
        userId: Int,
        selectedPackages: List<String>,
    ) {
        try {
            val targets =
                ScopeRestartContract.normalizeRestartPackages(selectedPackages)
            if (targets.isEmpty()) {
                OEnhanceLog.w("作用域应用重启任务没有通过白名单校验的目标包")
                return
            }
            if (SYSTEM_FRAMEWORK_SCOPE in targets) {
                OEnhanceLog.i("已选中系统框架，只重启系统框架")
                rebootSystem(loader)
                return
            }
            val token = Binder.clearCallingIdentity()
            try {
                OEnhanceLog.i(
                    "开始以系统框架身份重启作用域应用：user=$userId, " +
                        "packages=${targets.joinToString()}",
                )
                var handled = 0
                for (packageName in targets) {
                    if (!ScopeRestartContract.isRestartable(packageName)) {
                        OEnhanceLog.e("拒绝重启白名单之外或受保护的包：$packageName")
                        continue
                    }
                    try {
                        val packageUid = resolvePackageUid(loader, packageName, userId)
                        val snapshot =
                            if (packageUid > 0) {
                                snapshotProcesses(packageName, userId, packageUid)
                                    .also { identities ->
                                        if (identities == null) {
                                            OEnhanceLog.w(
                                                "无法读取 $PROC，跳过 $packageName " +
                                                    "(user=$userId) 的残留进程补杀",
                                            )
                                        }
                                    }
                            } else {
                                OEnhanceLog.w(
                                    "无法解析目标包 UID，跳过补杀：$packageName (user=$userId)",
                                )
                                null
                            }
                        HostReflection.invoke(
                            activityManager,
                            forceStop,
                            packageName,
                            userId,
                        )
                        OEnhanceLog.i(
                            "已请求系统停止作用域应用：$packageName (user=$userId)",
                        )
                        if (packageUid > 0 && snapshot != null && snapshot.isNotEmpty()) {
                            killSnapshotProcesses(
                                packageName,
                                userId,
                                packageUid,
                                snapshot,
                            )
                        }
                        handled += 1
                    } catch (error: Throwable) {
                        OEnhanceLog.e(
                            "系统停止作用域应用失败：$packageName (user=$userId)",
                            error,
                        )
                    }
                }
                OEnhanceLog.i(
                    "作用域应用重启指令处理完成：$handled/${targets.size}",
                )
            } finally {
                Binder.restoreCallingIdentity(token)
            }
        } catch (error: Throwable) {
            OEnhanceLog.e("作用域应用重启任务异常", error)
        } finally {
            requestPending.set(false)
        }
    }

    private fun rebootSystem(loader: ClassLoader): Boolean {
        val token = Binder.clearCallingIdentity()
        try {
            val binder =
                loader
                    .loadClass(SERVICE_MANAGER)
                    .getMethod(METHOD_GET_SERVICE, String::class.java)
                    .invoke(null, "power") as? IBinder
            if (binder == null) {
                OEnhanceLog.w("取不到 power 服务，无法重启系统")
                return false
            }
            val manager =
                loader
                    .loadClass("android.os.IPowerManager\$Stub")
                    .getMethod("asInterface", IBinder::class.java)
                    .invoke(null, binder)
            val reboot =
                loader
                    .loadClass("android.os.IPowerManager")
                    .getMethod(
                        "reboot",
                        Boolean::class.javaPrimitiveType,
                        String::class.java,
                        Boolean::class.javaPrimitiveType,
                    )
            reboot.invoke(manager, false, "OEnhance 重启作用域", false)
            OEnhanceLog.i("已调用系统重启接口")
            return true
        } catch (error: Throwable) {
            OEnhanceLog.e("调用系统重启接口失败", error)
            return false
        } finally {
            Binder.restoreCallingIdentity(token)
        }
    }

    private fun killSnapshotProcesses(
        packageName: String,
        userId: Int,
        packageUid: Int,
        snapshot: List<ProcessIdentity>,
    ) {
        var pending = snapshot
        var killAttempts = 0
        repeat(MAX_KILL_ROUNDS) { round ->
            val targets =
                pending.filter { identity ->
                    matchesIdentity(identity, packageName, userId, packageUid)
                }
            if (targets.isEmpty()) {
                val message =
                    if (round == 0) {
                        "$packageName (user=$userId) 原有进程已由 forceStopPackage 停止"
                    } else {
                        "$packageName (user=$userId) 旧进程已退出（补杀尝试 $killAttempts 次）"
                    }
                OEnhanceLog.i(message)
                return
            }
            if (round == 0) {
                OEnhanceLog.w(
                    "$packageName (user=$userId) 在 forceStopPackage 后仍有旧进程，" +
                        "开始按 PID+starttime 补杀：${targets.map { identity -> identity.pid }}",
                )
            }
            targets.forEach { identity ->
                if (!matchesIdentity(identity, packageName, userId, packageUid)) return@forEach
                runCatching { Process.killProcess(identity.pid) }
                    .onSuccess { killAttempts += 1 }
                    .onFailure { error ->
                        OEnhanceLog.w(
                            "$packageName 补杀 pid=${identity.pid} 失败：" +
                                "${error.javaClass.simpleName}",
                            error,
                        )
                    }
            }
            pending = targets
            try {
                Thread.sleep(KILL_RETRY_DELAY_MS)
            } catch (error: InterruptedException) {
                Thread.currentThread().interrupt()
                OEnhanceLog.w("等待 $packageName 残留进程退出时被中断", error)
                return
            }
        }
        val remaining =
            pending
                .filter { identity ->
                    matchesIdentity(identity, packageName, userId, packageUid)
                }
                .map { identity -> identity.pid }
        if (remaining.isEmpty()) {
            OEnhanceLog.i(
                "$packageName (user=$userId) 旧进程已退出（补杀尝试 $killAttempts 次）",
            )
        } else {
            OEnhanceLog.w(
                "$packageName (user=$userId) 仍有旧进程 $remaining " +
                    "（补杀尝试 $killAttempts 次）",
            )
        }
    }

    private fun snapshotProcesses(
        packageName: String,
        userId: Int,
        packageUid: Int,
    ): List<ProcessIdentity>? {
        val entries =
            runCatching { File(PROC).list() }.getOrNull()
                ?: return null
        val identities = ArrayList<ProcessIdentity>()
        for (entry in entries) {
            val pid = entry.toIntOrNull() ?: continue
            identityOf(pid, packageName, userId, packageUid)?.let(identities::add)
        }
        identities.sortBy { identity -> identity.pid }
        return identities
    }

    private fun matchesIdentity(
        identity: ProcessIdentity,
        packageName: String,
        userId: Int,
        packageUid: Int,
    ): Boolean {
        if (identity.pid == Process.myPid()) return false
        val current = identityOf(identity.pid, packageName, userId, packageUid) ?: return false
        return current.startTime == identity.startTime
    }

    private fun identityOf(
        pid: Int,
        packageName: String,
        userId: Int,
        packageUid: Int,
    ): ProcessIdentity? {
        if (pid == Process.myPid()) return null
        val commandLine =
            runCatching {
                    File("$PROC/$pid/cmdline")
                        .readText()
                        .substringBefore('\u0000')
                }
                .getOrNull() ?: return null
        val processNames = ScopeRestartContract.processNamesFor(packageName)
        if (
            processNames.none { name ->
                commandLine == name || commandLine.startsWith("$name:")
            }
        ) {
            return null
        }
        val uid = uidOf(pid) ?: return null
        if (uid != packageUid || uid / UID_PER_USER != userId) return null
        val startTime = startTimeOf(pid) ?: return null
        return ProcessIdentity(pid, startTime)
    }

    private fun uidOf(pid: Int): Int? {
        val line =
            runCatching {
                    File("$PROC/$pid/status")
                        .readLines()
                        .firstOrNull { value -> value.startsWith("Uid:") }
                }
                .getOrNull() ?: return null
        return line
            .substringAfter("Uid:")
            .trim()
            .split(' ', '\t')
            .firstOrNull { value -> value.isNotEmpty() }
            ?.toIntOrNull()
    }

    private fun startTimeOf(pid: Int): Long? {
        val stat =
            runCatching {
                    File("$PROC/$pid/stat")
                        .readText()
                }
                .getOrNull() ?: return null
        val nameEnd = stat.lastIndexOf(')')
        if (nameEnd < 0) return null
        return stat
            .substring(nameEnd + 1)
            .trim()
            .split(PROC_STAT_SEPARATOR)
            .getOrNull(PROC_STAT_START_TIME_INDEX)
            ?.toLongOrNull()
    }

    override fun restoreNativeState() {
        OEnhanceLog.i("作用域应用重启控制已停止")
    }

    private data class CachedUid(
        val uid: Int,
        val resolvedAt: Long,
    )

    private data class ProcessIdentity(
        val pid: Int,
        val startTime: Long,
    )

    private companion object {
        const val ACTIVITY_MANAGER_SERVICE = "com.android.server.am.ActivityManagerService"
        const val METHOD_FORCE_STOP = "forceStopPackage"
        val BROADCAST_ENTRY_NAMES = listOf("broadcastIntentWithFeature", "broadcastIntent")
        const val SERVICE_MANAGER = "android.os.ServiceManager"
        const val METHOD_GET_SERVICE = "getService"
        const val PACKAGE_SERVICE = "package"
        const val PACKAGE_MANAGER_INTERFACE = "android.content.pm.IPackageManager"
        const val METHOD_AS_INTERFACE = "asInterface"
        const val METHOD_GET_PACKAGE_UID = "getPackageUid"
        const val PROC = "/proc"
        const val UID_PER_USER = 100_000
        val PROC_STAT_SEPARATOR = Regex("\\s+")
        const val PROC_STAT_START_TIME_INDEX = 19
        const val MODULE_UID_TTL_MS = 30_000L
        const val MODULE_UID_RETRY_TTL_MS = 5_000L
        const val REJECTED_LOG_INTERVAL_MS = 30_000L
        const val MAX_KILL_ROUNDS = 3
        const val KILL_RETRY_DELAY_MS = 50L
    }
}
