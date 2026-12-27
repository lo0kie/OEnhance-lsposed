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
        listOf(
            SYSTEM_UI_PACKAGE,
            LAUNCHER_PACKAGE,
            SETTINGS_PACKAGE,
            PACKAGE_INSTALLER_PACKAGE,
            SUBSYSTEM_PACKAGE,
            NETWORK_SERVICE_PACKAGE,
            OPLUS_SCREENSHOT_PACKAGE,
            OPLUS_APP_PLATFORM_PACKAGE,
            OPLUS_SCREEN_RECORDER_PACKAGE,
            XIAOBU_KEYBOARD_PACKAGE,
            GALLERY_PACKAGE,
        )

    val RESTARTABLE_SCOPE_PACKAGES: List<String> =
        APP_SCOPE_PACKAGES.filterNot { packageName -> packageName in PROTECTED_PACKAGES } +
            SYSTEM_FRAMEWORK_SCOPE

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
