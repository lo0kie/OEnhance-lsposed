package com.lookie.oenhance.ui

import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.LsposedScope
import com.lookie.oenhance.contract.Strings

internal fun LsposedScope.scopeDisplayName(): String =
    I18n.get(
        when (this) {
            LsposedScope.SYSTEM_FRAMEWORK -> Strings.SCOPE_SYSTEM_FRAMEWORK
            LsposedScope.SYSTEM_UI -> Strings.SCOPE_SYSTEM_UI
            LsposedScope.LAUNCHER -> Strings.SCOPE_LAUNCHER
            LsposedScope.SETTINGS -> Strings.SCOPE_SETTINGS
            LsposedScope.PACKAGE_INSTALLER -> Strings.SCOPE_PACKAGE_INSTALLER
            LsposedScope.SUBSYSTEM -> Strings.SCOPE_SUBSYSTEM
            LsposedScope.NETWORK_SERVICE -> Strings.SCOPE_NETWORK_SERVICE
            LsposedScope.SCREENSHOT -> Strings.SCOPE_SCREENSHOT
            LsposedScope.APP_PLATFORM -> Strings.SCOPE_APP_PLATFORM
            LsposedScope.SCREEN_RECORDER -> Strings.SCOPE_SCREEN_RECORDER
            LsposedScope.XIAOBU_KEYBOARD -> Strings.SCOPE_XIAOBU_KEYBOARD
            LsposedScope.GALLERY -> Strings.SCOPE_GALLERY
            LsposedScope.PHONE_MANAGER -> Strings.SCOPE_PHONE_MANAGER
            LsposedScope.FILE_MANAGER -> Strings.SCOPE_FILE_MANAGER
            LsposedScope.SCREEN_RECOGNITION -> Strings.SCOPE_SCREEN_RECOGNITION
            LsposedScope.TETHERING -> Strings.SCOPE_TETHERING
        },
    )
