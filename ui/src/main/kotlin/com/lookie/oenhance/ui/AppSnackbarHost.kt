package com.lookie.oenhance.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.CustomSnackbar
import io.github.suqi8.coui.kmp.basic.SnackbarHost
import io.github.suqi8.coui.kmp.basic.SnackbarHostState
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.MaterialBackdropSpec
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import io.github.suqi8.coui.kmp.squircle.squircleSurface
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.COUIRoundCorner

@Composable
internal fun AppSnackbarHost(state: SnackbarHostState) {
    val colors = COUITheme.colorScheme
    val shape = remember { SquircleShape(COUIRoundCorner.L, COUIRoundCorner.UnspecifiedWeight) }
    val backdropSpec = remember(colors.isDark) { snackbarBackdropSpec(colors.isDark) }
    val backdropProvider = LocalMaterialBackdrop.current
    val backdropModifier =
        remember(backdropProvider, backdropSpec, shape) {
            backdropProvider?.materialBackdrop(backdropSpec, shape)
        }

    SnackbarHost(
        state = state,
        canSwipeToDismiss = false,
    ) { data ->
        CustomSnackbar(
            data = data,
            touchSlidable = false,
            pressFeedback = true,
        ) {
            Box(
                modifier =
                    Modifier
                        .padding(horizontal = 16.dp)
                        .squircleSurface(
                            color =
                                if (backdropProvider != null) {
                                    Color.Transparent
                                } else {
                                    colors.backgroundTop
                                },
                            cornerRadius = COUIRoundCorner.L,
                            weight = COUIRoundCorner.UnspecifiedWeight,
                        )
                        .then(backdropModifier ?: Modifier)
                        .border(0.5.dp, colors.outline, shape)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    text = data.visuals.message,
                    style = COUITheme.textStyles.bodyM,
                    color = colors.labelPrimary,
                )
            }
        }
    }
}

/**
 * The COUI 17 view-backdrop material of a secondary content button (25 raw pixels, SrcOver
 * #CCFFFFFF in light / #33FFFFFF in dark), used for the snackbar's frosted background.
 */
private fun snackbarBackdropSpec(isDark: Boolean): MaterialBackdropSpec =
    if (isDark) {
        MaterialBackdropSpec(
            blurRadiusPx = 25f,
            layer1 = Color(0x33FFFFFF),
            mode1 = BlendMode.SrcOver,
            layer2 = Color(0x00FFFFFF),
            mode2 = BlendMode.SrcOver,
        )
    } else {
        MaterialBackdropSpec(
            blurRadiusPx = 25f,
            layer1 = Color(0xCCFFFFFF),
            mode1 = BlendMode.SrcOver,
            layer2 = Color(0x00FFFFFF),
            mode2 = BlendMode.SrcOver,
        )
    }
