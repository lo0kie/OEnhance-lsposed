package com.lookie.oenhance.contract

object ScopeRestartContract {
    const val ACTION_RESTART_SCOPE_APPS = "$MODULE_PACKAGE.RESTART_SCOPE_APPS"

    val PROTECTED_PACKAGES: Set<String> =
        setOf(
            SYSTEM_FRAMEWORK_PACKAGE,
            SYSTEM_FRAMEWORK_SCOPE,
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
            SETTINGS_PACKAGE,
            PACKAGE_INSTALLER_PACKAGE,
            SUBSYSTEM_PACKAGE,
            NETWORK_SERVICE_PACKAGE,
        )

    val RESTARTABLE_SCOPE_PACKAGES: List<String> =
        APP_SCOPE_PACKAGES.filterNot { packageName -> packageName in PROTECTED_PACKAGES }

    fun isRestartable(packageName: String): Boolean =
        packageName in RESTARTABLE_SCOPE_PACKAGES
}
