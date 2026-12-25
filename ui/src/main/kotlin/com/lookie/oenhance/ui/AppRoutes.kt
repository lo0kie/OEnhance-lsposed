package com.lookie.oenhance.ui

import io.github.suqi8.coui.kmp.nav.core.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute : NavKey {
    @Serializable
    data object RootShell : AppRoute

    @Serializable
    data object CorePatch : AppRoute

    @Serializable
    data object XiaobuMaterial : AppRoute

    @Serializable
    data object StatusBarIconOrder : AppRoute

    @Serializable
    data object Scope : AppRoute

    @Serializable
    data class AppPicker(
        val selectionKey: String,
    ) : AppRoute
}
