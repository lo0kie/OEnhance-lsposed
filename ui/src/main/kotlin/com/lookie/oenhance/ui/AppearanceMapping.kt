package com.lookie.oenhance.ui

import com.lookie.oenhance.contract.AccentColor
import com.lookie.oenhance.contract.ThemeMode
import com.lookie.oenhance.designsystem.OEnhanceAccentColor
import com.lookie.oenhance.designsystem.OEnhanceThemeMode

fun ThemeMode.toDesignSystemThemeMode(): OEnhanceThemeMode =
    when (this) {
        ThemeMode.SYSTEM -> OEnhanceThemeMode.SYSTEM
        ThemeMode.LIGHT -> OEnhanceThemeMode.LIGHT
        ThemeMode.DARK -> OEnhanceThemeMode.DARK
    }

fun AccentColor.toDesignSystemAccentColor(): OEnhanceAccentColor =
    when (this) {
        AccentColor.SYSTEM -> OEnhanceAccentColor.SYSTEM
        AccentColor.BLUE -> OEnhanceAccentColor.BLUE
        AccentColor.GREEN -> OEnhanceAccentColor.GREEN
        AccentColor.ORANGE -> OEnhanceAccentColor.ORANGE
        AccentColor.PURPLE -> OEnhanceAccentColor.PURPLE
        AccentColor.PINK -> OEnhanceAccentColor.PINK
    }
