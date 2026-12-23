package com.lookie.oenhance.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.lookie.oenhance.contract.AccentColor
import com.lookie.oenhance.contract.AppLanguageMode
import com.lookie.oenhance.contract.DashboardSnapshot
import com.lookie.oenhance.contract.DEFAULT_FONT_SIZE_PERCENT
import com.lookie.oenhance.contract.DEFAULT_UI_SCALE_PERCENT
import com.lookie.oenhance.contract.FONT_SIZE_MAX_PERCENT
import com.lookie.oenhance.contract.FONT_SIZE_MIN_PERCENT
import com.lookie.oenhance.contract.FONT_SIZE_STEP_PERCENT
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.contract.ThemeMode
import com.lookie.oenhance.contract.UI_SCALE_MAX_PERCENT
import com.lookie.oenhance.contract.UI_SCALE_MIN_PERCENT
import com.lookie.oenhance.contract.UI_SCALE_STEP_PERCENT
import com.lookie.oenhance.designsystem.AppGlyph
import com.lookie.oenhance.designsystem.OEnhanceIcon
import com.lookie.oenhance.designsystem.accentPreviewColor
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.MarqueeText
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TopAppBar
import io.github.suqi8.coui.kmp.blur.TopAppBarGlow
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.LocalPanelMaterialBlur
import io.github.suqi8.coui.kmp.effect.LocalPopupMaterialBlur
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.basic.ArrowRight
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.OverlayDropdownPreference
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.preference.SliderPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.COUILayoutGrid
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: DashboardSnapshot,
    onUiScalePercentChange: (Int) -> Unit,
    onFontSizePercentChange: (Int) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentColorChange: (AccentColor) -> Unit,
    onLanguageChange: (AppLanguageMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val colors = COUITheme.colorScheme
    val backdrop = rememberPageBackdrop()
    val materialBackdrop = rememberMaterialBackdropProvider(backdrop)
    val popupBlur = rememberPopupMaterialBlur(backdrop)
    val scrollBehavior = COUIScrollBehavior()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets =
            WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
            ),
        topBar = {
            CompositionLocalProvider(LocalMaterialBackdrop provides materialBackdrop) {
                TopAppBar(
                    title = I18n.get(Strings.UI_SETTINGS),
                    color =
                        if (backdrop != null) {
                            Color.Transparent
                        } else {
                            colors.backgroundWithCard
                        },
                    largeTitle = I18n.get(Strings.UI_SETTINGS),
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
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .scrollEndHaptic()
                            .overScrollVertical()
                            .nestedScroll(scrollBehavior.nestedScrollConnection)
                            .verticalScroll(
                                state = scrollState,
                                flingBehavior = rememberCOUIFlingBehavior(),
                            ),
                ) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(paddingValues)
                                .padding(
                                    top = COUILayoutGrid.GutterExpanded,
                                    bottom = COUILayoutGrid.MarginLarge,
                                )
                                .padding(bottom = LocalAppBottomInset.current),
                    ) {
                        PreferenceCategory(title = I18n.get(Strings.UI_APPEARANCE))
                        SectionCard {
                            item(key = "ui_scale") {
                                PercentSliderPreference(
                                    value = state.settings.uiScalePercent,
                                    min = UI_SCALE_MIN_PERCENT,
                                    max = UI_SCALE_MAX_PERCENT,
                                    step = UI_SCALE_STEP_PERCENT,
                                    defaultValue = DEFAULT_UI_SCALE_PERCENT,
                                    title = I18n.get(Strings.UI_SCALE_TITLE),
                                    summary = I18n.get(Strings.UI_SCALE_SUMMARY),
                                    glyph = AppGlyph.UI_SCALE,
                                    onValueChange = onUiScalePercentChange,
                                )
                            }
                            item(key = "font_size") {
                                PercentSliderPreference(
                                    value = state.settings.fontSizePercent,
                                    min = FONT_SIZE_MIN_PERCENT,
                                    max = FONT_SIZE_MAX_PERCENT,
                                    step = FONT_SIZE_STEP_PERCENT,
                                    defaultValue = DEFAULT_FONT_SIZE_PERCENT,
                                    title = I18n.get(Strings.UI_FONT_SIZE_TITLE),
                                    summary = I18n.get(Strings.UI_FONT_SIZE_SUMMARY),
                                    glyph = AppGlyph.FONT_SIZE,
                                    onValueChange = onFontSizePercentChange,
                                )
                            }
                            item(key = "theme_mode") {
                                ThemeModePreference(
                                    current = state.settings.themeMode,
                                    onValueChange = onThemeModeChange,
                                )
                            }
                            item(key = "accent_color") {
                                AccentColorPreference(
                                    current = state.settings.accentColor,
                                    onValueChange = onAccentColorChange,
                                )
                            }
                            item(key = "language") {
                                LanguagePreference(
                                    current = state.settings.language,
                                    onValueChange = onLanguageChange,
                                )
                            }
                        }

                        PreferenceCategory(title = I18n.get(Strings.UI_ABOUT))
                        SectionCard {
                            item(key = "version") {
                                BasicComponent(
                                    title = I18n.get(Strings.UI_VERSION),
                                    startAction = {
                                        OEnhanceIcon(AppGlyph.VERSION)
                                    },
                                    endActions = {
                                        Text(
                                            text =
                                                state.platform.appVersion.ifBlank {
                                                    I18n.get(Strings.UI_UNKNOWN)
                                                },
                                            style = COUITheme.textStyles.bodyM,
                                            color = COUITheme.colorScheme.labelSecondary,
                                        )
                                    },
                                )
                            }
                            item(key = "platform") {
                                BasicComponent(
                                    startAction = {
                                        OEnhanceIcon(AppGlyph.DEVICE)
                                    },
                                ) {
                                    MarqueeSummary(
                                        title = I18n.get(Strings.UI_PLATFORM_TITLE),
                                        summary = platformSummary(state),
                                    )
                                }
                            }
                            item(key = "repository") {
                                BasicComponent(
                                    startAction = {
                                        OEnhanceIcon(AppGlyph.REPOSITORY)
                                    },
                                    endActions = {
                                        Icon(
                                            imageVector = COUIIcons.Basic.ArrowRight,
                                            contentDescription = null,
                                            modifier =
                                                Modifier
                                                    .padding(start = 4.dp)
                                                    .size(width = 12.dp, height = 24.dp),
                                            tint = COUITheme.colorScheme.labelTertiary,
                                        )
                                    },
                                    onClick = {
                                        runCatching {
                                                context.startActivity(
                                                    Intent(
                                                        Intent.ACTION_VIEW,
                                                        Uri.parse(REPOSITORY_URL),
                                                    ),
                                                )
                                            }
                                            .fold({}, {})
                                    },
                                ) {
                                    MarqueeSummary(
                                        title = I18n.get(Strings.UI_REPOSITORY),
                                        summary = REPOSITORY_URL,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(COUILayoutGrid.GutterExpanded))
                    }
                }
            }
        }
    }
}

@Composable
private fun MarqueeSummary(
    title: String,
    summary: String,
) {
    Text(
        text = title,
        style = COUITheme.textStyles.headlineXS,
        color = COUITheme.colorScheme.labelPrimary,
    )
    MarqueeText(
        text = summary,
        modifier = Modifier.fillMaxWidth(),
        style = COUITheme.textStyles.bodyS,
        color = COUITheme.colorScheme.labelSecondary,
        spacing = 40.dp,
    )
}

@Composable
private fun SectionCard(content: io.github.suqi8.coui.kmp.basic.CardListGroupScope.() -> Unit) {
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

private fun platformSummary(state: DashboardSnapshot): String {
    val platform = state.platform
    val unknown = I18n.get(Strings.UI_UNKNOWN)
    return I18n.format(
        Strings.UI_PLATFORM_SUMMARY,
        "manufacturer" to platform.manufacturer.ifBlank { unknown },
        "model" to platform.model.ifBlank { unknown },
        "android" to platform.androidVersion.ifBlank { unknown },
        "rom" to platform.displayId.ifBlank { unknown },
    )
}

@Composable
private fun PercentSliderPreference(
    value: Int,
    min: Int,
    max: Int,
    step: Int,
    defaultValue: Int,
    title: String,
    summary: String,
    glyph: AppGlyph,
    onValueChange: (Int) -> Unit,
) {
    var draggedValue by remember(value) { mutableFloatStateOf(value.toFloat()) }
    SliderPreference(
        value = draggedValue,
        onValueChange = { raw ->
            draggedValue = snapToStep(raw.roundToInt(), min, max, step).toFloat()
        },
        onValueChangeFinished = {
            onValueChange(draggedValue.roundToInt())
        },
        title = title,
        summary = summary,
        startAction = {
            OEnhanceIcon(glyph)
        },
        valueText =
            I18n.format(
                Strings.UI_PERCENT,
                "value" to draggedValue.roundToInt().toString(),
            ),
        valueRange = min.toFloat()..max.toFloat(),
        steps = ((max - min) / step - 1).coerceAtLeast(0),
        keyPoints = listOf(defaultValue.toFloat()),
        magnetThreshold = 0f,
    )
}

@Composable
private fun ThemeModePreference(
    current: ThemeMode,
    onValueChange: (ThemeMode) -> Unit,
) {
    OverlayDropdownPreference(
        items =
            ThemeMode.entries.map { mode ->
                I18n.get(mode.titleKey())
            },
        selectedIndex = ThemeMode.entries.indexOf(current),
        onSelectedIndexChange = { index ->
            ThemeMode.entries.getOrNull(index)?.let(onValueChange)
        },
        title = I18n.get(Strings.UI_THEME_MODE_TITLE),
        summary = I18n.get(Strings.UI_THEME_MODE_SUMMARY),
        startAction = {
            OEnhanceIcon(AppGlyph.THEME_MODE)
        },
    )
}

@Composable
private fun AccentColorPreference(
    current: AccentColor,
    onValueChange: (AccentColor) -> Unit,
) {
    OverlayDropdownPreference(
        items =
            AccentColor.entries.map { color ->
                I18n.get(color.titleKey())
            },
        selectedIndex = AccentColor.entries.indexOf(current),
        onSelectedIndexChange = { index ->
            AccentColor.entries.getOrNull(index)?.let(onValueChange)
        },
        title = I18n.get(Strings.UI_ACCENT_COLOR_TITLE),
        summary = I18n.get(Strings.UI_ACCENT_COLOR_SUMMARY),
        startAction = {
            OEnhanceIcon(
                glyph = AppGlyph.APPEARANCE,
                tint = accentPreviewColor(current.toDesignSystemAccentColor()),
            )
        },
    )
}

@Composable
private fun LanguagePreference(
    current: AppLanguageMode,
    onValueChange: (AppLanguageMode) -> Unit,
) {
    OverlayDropdownPreference(
        items =
            AppLanguageMode.entries.map { language ->
                I18n.get(language.titleKey())
            },
        selectedIndex = AppLanguageMode.entries.indexOf(current),
        onSelectedIndexChange = { index ->
            AppLanguageMode.entries.getOrNull(index)?.let(onValueChange)
        },
        title = I18n.get(Strings.UI_LANGUAGE_TITLE),
        summary = I18n.get(Strings.UI_LANGUAGE_SUMMARY),
        startAction = {
            OEnhanceIcon(AppGlyph.LANGUAGE)
        },
    )
}

private fun ThemeMode.titleKey(): String =
    when (this) {
        ThemeMode.SYSTEM -> Strings.UI_THEME_SYSTEM
        ThemeMode.LIGHT -> Strings.UI_THEME_LIGHT
        ThemeMode.DARK -> Strings.UI_THEME_DARK
    }

private fun AppLanguageMode.titleKey(): String =
    when (this) {
        AppLanguageMode.SYSTEM -> Strings.UI_THEME_SYSTEM
        AppLanguageMode.ZH_CN -> Strings.UI_LANGUAGE_CHINESE
    }

private fun AccentColor.titleKey(): String =
    when (this) {
        AccentColor.SYSTEM -> Strings.UI_ACCENT_SYSTEM
        AccentColor.BLUE -> Strings.UI_ACCENT_BLUE
        AccentColor.GREEN -> Strings.UI_ACCENT_GREEN
        AccentColor.ORANGE -> Strings.UI_ACCENT_ORANGE
        AccentColor.PURPLE -> Strings.UI_ACCENT_PURPLE
        AccentColor.PINK -> Strings.UI_ACCENT_PINK
    }

private fun snapToStep(
    value: Int,
    min: Int,
    max: Int,
    step: Int,
): Int {
    val clamped = value.coerceIn(min, max)
    val offset = clamped - min
    return (min + ((offset + step / 2) / step) * step).coerceIn(min, max)
}

private const val REPOSITORY_URL =
    "https://github.com/lo0kie/OEnhance-lsposed"
