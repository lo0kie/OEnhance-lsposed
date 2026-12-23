package com.lookie.oenhance.ui

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.lookie.oenhance.contract.DashboardSnapshot
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.contract.XIAOBU_STYLE_BLUR_MAX_PX
import com.lookie.oenhance.contract.XIAOBU_STYLE_BLUR_MIN_PX
import com.lookie.oenhance.contract.XIAOBU_STYLE_OPACITY_MAX_PERCENT
import com.lookie.oenhance.contract.XIAOBU_STYLE_OPACITY_MIN_PERCENT
import com.lookie.oenhance.contract.XIAOBU_STYLE_VALUE_FOLLOW_NATIVE
import com.lookie.oenhance.designsystem.AppGlyph
import com.lookie.oenhance.designsystem.imageVector
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TopAppBar
import io.github.suqi8.coui.kmp.basic.TopTips
import io.github.suqi8.coui.kmp.blur.TopAppBarGlow
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.LocalPanelMaterialBlur
import io.github.suqi8.coui.kmp.effect.LocalPopupMaterialBlur
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.preference.SliderPreference
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.COUILayoutGrid
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic
import kotlin.math.roundToInt

@Composable
fun XiaobuMaterialScreen(
    state: DashboardSnapshot,
    moduleActive: Boolean?,
    onEnabledChange: (Boolean) -> Unit,
    onSmartCornersChange: (Boolean) -> Unit,
    onCustomStyleChange: (Boolean) -> Unit,
    onStyleOpacityChange: (Int) -> Unit,
    onStyleBlurChange: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val colors = COUITheme.colorScheme
    val backdrop = rememberPageBackdrop()
    val materialBackdrop = rememberMaterialBackdropProvider(backdrop)
    val popupBlur = rememberPopupMaterialBlur(backdrop)
    val scrollBehavior = COUIScrollBehavior()
    val controlsEnabled = moduleActive == true
    val settings = state.settings
    val styleControlsEnabled =
        controlsEnabled && settings.xiaobuMaterialEnabled
    val title = I18n.get(Strings.FEATURE_XIAOBU_MATERIAL_TITLE)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            CompositionLocalProvider(
                LocalMaterialBackdrop provides materialBackdrop,
                LocalPopupMaterialBlur provides popupBlur,
            ) {
                TopAppBar(
                    title = title,
                    largeTitle = title,
                    color =
                        if (backdrop != null) {
                            Color.Transparent
                        } else {
                            colors.backgroundWithCard
                        },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            material = true,
                        ) {
                            Icon(
                                imageVector = AppGlyph.BACK.imageVector(),
                                contentDescription = I18n.get(Strings.UI_BACK),
                            )
                        }
                    },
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
        },
    ) { paddingValues ->
        CompositionLocalProvider(
            LocalOverscrollFactory provides null,
            LocalPopupMaterialBlur provides popupBlur,
            LocalPanelMaterialBlur provides popupBlur,
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (backdrop != null) {
                                Modifier.layerBackdrop(backdrop)
                            } else {
                                Modifier
                            },
                        ),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .scrollEndHaptic()
                            .overScrollVertical()
                            .nestedScroll(scrollBehavior.nestedScrollConnection)
                            .verticalScroll(
                                state = scrollState,
                                flingBehavior = rememberCOUIFlingBehavior(),
                            )
                            .padding(paddingValues)
                            .padding(
                                top = COUILayoutGrid.GutterExpanded,
                                bottom = COUILayoutGrid.MarginLarge,
                            ),
                ) {
                    TopTips(
                        text = I18n.get(Strings.UI_MODULE_DISABLED_TIP),
                        visible = moduleActive == false,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal =
                                        COUILayoutGrid.CardMarginHorizontal,
                                )
                                .padding(
                                    bottom = COUILayoutGrid.CardMarginHorizontal,
                                ),
                    )

                    PreferenceCategory(title = I18n.get(Strings.XIAOBU_APPEARANCE))
                    XiaobuSectionCard {
                        item(key = "xiaobu_enabled") {
                            SwitchPreference(
                                checked = settings.xiaobuMaterialEnabled,
                                onCheckedChange = { enabled ->
                                    if (controlsEnabled) {
                                        onEnabledChange(enabled)
                                    }
                                },
                                title = I18n.get(Strings.XIAOBU_ENABLE_TITLE),
                                summary = I18n.get(Strings.XIAOBU_ENABLE_SUMMARY),
                                enabled = controlsEnabled,
                            )
                        }
                        item(key = "xiaobu_smart_corners") {
                            SwitchPreference(
                                checked = settings.xiaobuSmartCornersEnabled,
                                onCheckedChange = { enabled ->
                                    if (styleControlsEnabled) {
                                        onSmartCornersChange(enabled)
                                    }
                                },
                                title =
                                    I18n.get(Strings.XIAOBU_SMART_CORNERS_TITLE),
                                summary =
                                    I18n.get(
                                        Strings.XIAOBU_SMART_CORNERS_SUMMARY,
                                    ),
                                enabled = styleControlsEnabled,
                            )
                        }
                        item(key = "xiaobu_custom_style") {
                            SwitchPreference(
                                checked = settings.xiaobuCustomStyleEnabled,
                                onCheckedChange = { enabled ->
                                    if (styleControlsEnabled) {
                                        onCustomStyleChange(enabled)
                                    }
                                },
                                title =
                                    I18n.get(Strings.XIAOBU_CUSTOM_STYLE_TITLE),
                                summary =
                                    I18n.get(
                                        Strings.XIAOBU_CUSTOM_STYLE_SUMMARY,
                                    ),
                                enabled = styleControlsEnabled,
                            )
                        }
                    }

                    PreferenceCategory(title = I18n.get(Strings.XIAOBU_STYLE))
                    XiaobuSectionCard {
                        item(key = "xiaobu_style_opacity") {
                            OptionalStyleSlider(
                                storedValue =
                                    settings.xiaobuStyleOpacityPercent,
                                fallbackValue = DEFAULT_NATIVE_OPACITY_PERCENT,
                                min = XIAOBU_STYLE_OPACITY_MIN_PERCENT,
                                max = XIAOBU_STYLE_OPACITY_MAX_PERCENT,
                                title = I18n.get(Strings.XIAOBU_OPACITY_TITLE),
                                summary =
                                    I18n.get(Strings.XIAOBU_OPACITY_SUMMARY),
                                valueText = { value ->
                                    I18n.format(
                                        Strings.UI_PERCENT,
                                        "value" to value.toString(),
                                    )
                                },
                                enabled = styleControlsEnabled,
                                onValueChange = onStyleOpacityChange,
                            )
                        }
                        item(key = "xiaobu_style_blur") {
                            OptionalStyleSlider(
                                storedValue = settings.xiaobuStyleBlurRadiusPx,
                                fallbackValue = DEFAULT_NATIVE_BLUR_RADIUS_PX,
                                min = XIAOBU_STYLE_BLUR_MIN_PX,
                                max = XIAOBU_STYLE_BLUR_MAX_PX,
                                title = I18n.get(Strings.XIAOBU_BLUR_TITLE),
                                summary =
                                    I18n.get(Strings.XIAOBU_BLUR_SUMMARY),
                                valueText = { value ->
                                    I18n.format(
                                        Strings.XIAOBU_PX_VALUE,
                                        "value" to value.toString(),
                                    )
                                },
                                enabled = styleControlsEnabled,
                                onValueChange = onStyleBlurChange,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(COUILayoutGrid.GutterExpanded))
                }
            }
        }
    }
}

@Composable
private fun XiaobuSectionCard(
    content: io.github.suqi8.coui.kmp.basic.CardListGroupScope.() -> Unit,
) {
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = COUILayoutGrid.CardMarginHorizontal)
                .padding(bottom = COUILayoutGrid.CardMarginHorizontal),
    ) {
        CardListGroup {
            content()
        }
    }
}

@Composable
private fun OptionalStyleSlider(
    storedValue: Int,
    fallbackValue: Int,
    min: Int,
    max: Int,
    title: String,
    summary: String,
    valueText: (Int) -> String,
    enabled: Boolean,
    onValueChange: (Int) -> Unit,
) {
    val visualValue =
        if (storedValue == XIAOBU_STYLE_VALUE_FOLLOW_NATIVE) {
            fallbackValue
        } else {
            storedValue
        }
    var draggedValue by remember(storedValue) {
        mutableFloatStateOf(visualValue.toFloat())
    }
    SliderPreference(
        value = draggedValue,
        onValueChange = { raw ->
            draggedValue = raw.roundToInt().coerceIn(min, max).toFloat()
        },
        onValueChangeFinished = {
            onValueChange(draggedValue.roundToInt().coerceIn(min, max))
        },
        title = title,
        summary = summary,
        valueText =
            valueText(draggedValue.roundToInt().coerceIn(min, max)),
        valueRange = min.toFloat()..max.toFloat(),
        steps = (max - min - 1).coerceAtLeast(0),
        keyPoints = listOf(fallbackValue.toFloat()),
        magnetThreshold = 0f,
        enabled = enabled,
    )
}

private const val DEFAULT_NATIVE_OPACITY_PERCENT = 80
private const val DEFAULT_NATIVE_BLUR_RADIUS_PX = 150
