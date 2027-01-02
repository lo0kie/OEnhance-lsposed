package com.lookie.oenhance.contract

object ScopeRestartContract {
    const val ACTION_RESTART_SCOPE_APPS = "$MODULE_PACKAGE.RESTART_SCOPE_APPS"
    const val EXTRA_SCOPE_PACKAGES = "$MODULE_PACKAGE.extra.RESTART_SCOPE_PACKAGES"

    val PROTECTED_PACKAGES: Set<String> =
        setOf(
            SYSTEM_FRAMEWORK_PACKAGE,
            MODULE_PACKAGE,
            "org.lsposed.manager",
            "org.lsposed.lspd",
            "lspd",
            "system_server",
            "zygote",
            "zygote64",
        )

    val APP_SCOPE_PACKAGES: List<String> =
        LsposedScope.entries
            .filter { scope -> scope != LsposedScope.SYSTEM_FRAMEWORK }
            .map { scope -> scope.identifier }

    // 与系统网络栈共用 UID 与进程，停止该包会杀死网络栈并触发 system_server 崩溃重启。
    val UNSAFE_RESTART_PACKAGES: Set<String> =
        setOf(TETHERING_PACKAGE)

    val RESTART_DIALOG_PACKAGES: List<String> =
        APP_SCOPE_PACKAGES.filterNot { packageName -> packageName in PROTECTED_PACKAGES } +
            SYSTEM_FRAMEWORK_SCOPE

    val RESTARTABLE_SCOPE_PACKAGES: List<String> =
        RESTART_DIALOG_PACKAGES.filterNot { packageName ->
            packageName in UNSAFE_RESTART_PACKAGES
        }

    fun isRestartable(packageName: String): Boolean =
        packageName in RESTARTABLE_SCOPE_PACKAGES

    fun normalizeRestartPackages(packageNames: Collection<String>): List<String> =
        packageNames
            .asSequence()
            .filter(::isRestartable)
            .distinct()
            .toList()

    fun normalizeScopedRestartPackages(
        requestedPackageNames: Collection<String>,
        selectedScopePackages: Set<String>,
    ): List<String> =
        requestedPackageNames
            .asSequence()
            .filter { packageName ->
                isRestartable(packageName) && packageName in selectedScopePackages
            }
            .distinct()
            .toList()
}
