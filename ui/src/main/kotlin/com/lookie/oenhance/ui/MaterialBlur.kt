package com.lookie.oenhance.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.github.suqi8.coui.kmp.blur.Backdrop
import io.github.suqi8.coui.kmp.blur.LayerBackdrop
import io.github.suqi8.coui.kmp.blur.MaterialBlendMode
import io.github.suqi8.coui.kmp.blur.MaterialBlurStyle
import io.github.suqi8.coui.kmp.blur.ViewBlurStyle
import io.github.suqi8.coui.kmp.blur.couiMaterialBlur
import io.github.suqi8.coui.kmp.blur.couiViewBlur
import io.github.suqi8.coui.kmp.blur.isRuntimeShaderSupported
import io.github.suqi8.coui.kmp.blur.rememberLayerBackdrop
import io.github.suqi8.coui.kmp.effect.MaterialBackdropProvider
import io.github.suqi8.coui.kmp.effect.MaterialBackdropSpec
import io.github.suqi8.coui.kmp.effect.MaterialBlurBlendMode
import io.github.suqi8.coui.kmp.effect.MaterialBlurProvider
import io.github.suqi8.coui.kmp.effect.MaterialBlurSpec
import io.github.suqi8.coui.kmp.theme.COUITheme

@Composable
internal fun rememberPageBackdrop(): LayerBackdrop? {
    if (!isRuntimeShaderSupported()) return null
    return rememberLayerBackdrop(
        backgroundColor = COUITheme.colorScheme.backgroundWithCard,
    )
}

@Composable
internal fun rememberPopupMaterialBlur(backdrop: Backdrop?): MaterialBlurProvider? {
    if (backdrop == null || !isRuntimeShaderSupported()) return null
    return remember(backdrop) {
        MaterialBlurProvider { spec, shape ->
            Modifier.couiMaterialBlur(
                backdrop = backdrop,
                style = spec.toMaterialBlurStyle(),
                shape = shape,
            )
        }
    }
}

@Composable
internal fun rememberMaterialBackdropProvider(backdrop: Backdrop?): MaterialBackdropProvider? {
    if (backdrop == null || !isRuntimeShaderSupported()) return null
    return remember(backdrop) {
        MaterialBackdropProvider { spec, shape ->
            Modifier.couiViewBlur(
                backdrop = backdrop,
                style = spec.toViewBlurStyle(),
                shape = shape,
            )
        }
    }
}

private fun MaterialBlurSpec.toMaterialBlurStyle(): MaterialBlurStyle =
    MaterialBlurStyle(
        blurRadiusPx = blurRadiusPx,
        mixColor = mixColor,
        blendColor = blendColor,
        blendMode =
            when (blendMode) {
                MaterialBlurBlendMode.Overlay -> MaterialBlendMode.Overlay
                MaterialBlurBlendMode.ColorDodge -> MaterialBlendMode.ColorDodge
                MaterialBlurBlendMode.GlowOverlay -> MaterialBlendMode.GlowOverlay
                MaterialBlurBlendMode.GlowColorDodge -> MaterialBlendMode.GlowColorDodge
            },
    )

private fun MaterialBackdropSpec.toViewBlurStyle(): ViewBlurStyle =
    ViewBlurStyle(
        blurRadiusPx = blurRadiusPx,
        layer1 = layer1,
        mode1 = mode1,
        layer2 = layer2,
        mode2 = mode2,
    )
