package com.lookie.oenhance.ui

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.ScrollBehavior
import io.github.suqi8.coui.kmp.basic.TopAppBar
import io.github.suqi8.coui.kmp.basic.TopAppBarSearchState
import io.github.suqi8.coui.kmp.blur.LayerBackdrop
import io.github.suqi8.coui.kmp.blur.TopAppBarGlow
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.LocalPanelMaterialBlur
import io.github.suqi8.coui.kmp.effect.LocalPopupMaterialBlur
import io.github.suqi8.coui.kmp.effect.MaterialBackdropProvider
import io.github.suqi8.coui.kmp.effect.MaterialBlurProvider
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.COUILayoutGrid

internal data class OEnhancePageMaterial(
    val backdrop: LayerBackdrop?,
    val materialBackdrop: MaterialBackdropProvider?,
    val popupBlur: MaterialBlurProvider?,
)

private class OEnhancePagePaddingValues(
    private val base: PaddingValues,
) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp =
        base.calculateLeftPadding(layoutDirection)

    override fun calculateTopPadding(): Dp =
        base.calculateTopPadding() + COUILayoutGrid.GutterExpanded

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp =
        base.calculateRightPadding(layoutDirection)

    override fun calculateBottomPadding(): Dp =
        base.calculateBottomPadding() + COUILayoutGrid.MarginLarge
}

internal fun pullRefreshTexts(): List<String> =
    listOf(
        I18n.get(Strings.UI_PULL_REFRESH_PULL),
        I18n.get(Strings.UI_PULL_REFRESH_RELEASE),
        I18n.get(Strings.UI_PULL_REFRESH_REFRESHING),
        I18n.get(Strings.UI_PULL_REFRESH_DONE),
    )

@Composable
internal fun rememberOEnhancePageMaterial(): OEnhancePageMaterial {
    val backdrop = rememberPageBackdrop()
    return OEnhancePageMaterial(
        backdrop = backdrop,
        materialBackdrop = rememberMaterialBackdropProvider(backdrop),
        popupBlur = rememberPopupMaterialBlur(backdrop),
    )
}

@Composable
internal fun OEnhancePageScaffold(
    topBar: @Composable (OEnhancePageMaterial) -> Unit,
    modifier: Modifier = Modifier,
    contentWindowInsets: WindowInsets =
        WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
    content: @Composable (PaddingValues, OEnhancePageMaterial) -> Unit,
) {
    val material = rememberOEnhancePageMaterial()
    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = contentWindowInsets,
        topBar = {
            CompositionLocalProvider(
                LocalMaterialBackdrop provides material.materialBackdrop,
                LocalPopupMaterialBlur provides material.popupBlur,
                LocalPanelMaterialBlur provides material.popupBlur,
            ) {
                topBar(material)
            }
        },
    ) { paddingValues ->
        CompositionLocalProvider(LocalOverscrollFactory provides null) {
            val pagePaddingValues =
                remember(paddingValues) {
                    OEnhancePagePaddingValues(paddingValues)
                }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .then(
                            material.backdrop?.let { Modifier.layerBackdrop(it) }
                                ?: Modifier,
                        ),
            ) {
                CompositionLocalProvider(
                    LocalPopupMaterialBlur provides material.popupBlur,
                    LocalPanelMaterialBlur provides material.popupBlur,
                ) {
                    content(pagePaddingValues, material)
                }
            }
        }
    }
}

@Composable
internal fun OEnhanceTopAppBar(
    title: String,
    scrollBehavior: ScrollBehavior,
    material: OEnhancePageMaterial,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    hideSubtitleOnCollapse: Boolean = false,
    largeTitle: String = title,
    searchState: TopAppBarSearchState? = null,
    bottomContent: @Composable () -> Unit = {},
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = COUITheme.colorScheme
    val backdrop = material.backdrop
    TopAppBar(
        title = title,
        modifier = modifier,
        subtitle = subtitle,
        hideSubtitleOnCollapse = hideSubtitleOnCollapse,
        color =
            if (backdrop != null) {
                Color.Transparent
            } else {
                colors.backgroundWithCard
            },
        largeTitle = largeTitle,
        searchState = searchState,
        bottomContent = bottomContent,
        navigationIcon = navigationIcon,
        actions = actions,
        scrollBehavior = scrollBehavior,
        glow =
            if (backdrop != null) {
                {
                    TopAppBarGlow(
                        backdrop = backdrop,
                        scrollOffsetPx = {
                            scrollBehavior.state.glowScrollOffsetPx
                        },
                        isDark = colors.isDark,
                        baseColor = colors.backgroundWithCard,
                        enabled = true,
                    )
                }
            } else {
                null
            },
    )
}
