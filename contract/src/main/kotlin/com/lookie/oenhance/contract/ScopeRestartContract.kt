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

    val RESTARTABLE_SCOPE_PACKAGES: List<String> =
        APP_SCOPE_PACKAGES.filterNot { packageName -> packageName in PROTECTED_PACKAGES } +
            SYSTEM_FRAMEWORK_SCOPE

    fun isRestartable(packageName: String): Boolean =
        packageName in RESTARTABLE_SCOPE_PACKAGES

    fun processNamesFor(packageName: String): List<String> =
        listOf(packageName) + PROCESS_ALIASES[packageName].orEmpty()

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

    private val PROCESS_ALIASES: Map<String, List<String>> =
        mapOf(
            // Tethering APK 没有独立进程，实际与 NetworkStack 共用该进程。
            TETHERING_PACKAGE to listOf("com.android.networkstack.process"),
        )
}
