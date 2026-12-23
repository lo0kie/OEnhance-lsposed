package com.lookie.oenhance.inject

import android.content.pm.ApplicationInfo
import com.lookie.oenhance.contract.MODULE_PACKAGE
import com.lookie.oenhance.contract.SYSTEM_FRAMEWORK_PACKAGE

internal object DarkModeInstalledAppPolicy {
    fun isEligible(
        packageName: String,
        flags: Int,
    ): Boolean =
        packageName != MODULE_PACKAGE &&
            packageName != SYSTEM_FRAMEWORK_PACKAGE &&
            (
                flags and
                    (
                        ApplicationInfo.FLAG_SYSTEM or
                            ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
                    )
            ) == 0

    fun shouldUseDark(openByUser: Boolean): Boolean = openByUser
}
