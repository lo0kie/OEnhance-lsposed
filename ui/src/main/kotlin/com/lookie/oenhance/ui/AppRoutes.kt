package com.lookie.oenhance.ui

import io.github.suqi8.coui.kmp.nav.core.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute : NavKey {
    @Serializable
    data object Dashboard : AppRoute

    @Serializable
    data object Settings : AppRoute
}
