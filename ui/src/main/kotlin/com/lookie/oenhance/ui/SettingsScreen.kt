package com.lookie.oenhance.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import com.lookie.oenhance.designsystem.OEnhanceColorSwatch
import com.lookie.oenhance.designsystem.OEnhanceIcon
import com.lookie.oenhance.designsystem.accentPreviewColor
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.DropdownEntry
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.preference.OverlayDropdownPreference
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
fun SettingsScreen(
    state: DashboardSnapshot,
    onUiScalePercentChange: (Int) -> Unit,
    onFontSizePercentChange: (Int) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentColorChange: (AccentColor) -> Unit,
    onLanguageChange: (AppLanguageMode) -> Unit,
    onHideModuleFromRecentsChange: (Boolean) -> Unit,
    onHideModuleLauncherIconChange: (Boolean) -> Unit,
    onUseFloatingBottomBarChange: (Boolean) -> Unit,
    onVerboseLogEnabledChange: (Boolean) -> Unit,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val scrollBehavior = COUIScrollBehavior()
    var showImportConfirm by remember { mutableStateOf(false) }

    OEnhancePageScaffold(
        modifier = modifier,
        topBar = { material ->
            OEnhanceTopAppBar(
                title = I18n.get(Strings.UI_SETTINGS),
                subtitle = I18n.get(Strings.UI_SETTINGS_SUMMARY),
                scrollBehavior = scrollBehavior,
                material = material,
            )
        },
    ) { paddingValues, _ ->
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
                Spacer(modifier = Modifier.height(COUILayoutGrid.GutterExpanded))
                PreferenceCategory(title = I18n.get(Strings.UI_APP_BEHAVIOR))
                SectionCard {
                    item(key = "hide_module_from_recents") {
                        SwitchPreference(
                            checked = state.settings.hideModuleFromRecentsEnabled,
                            onCheckedChange = onHideModuleFromRecentsChange,
                            title = I18n.get(Strings.UI_HIDE_MODULE_FROM_RECENTS_TITLE),
                            summary =
                                I18n.get(
                                    Strings.UI_HIDE_MODULE_FROM_RECENTS_SUMMARY,
                                ),
                            startAction = {
                                OEnhanceIcon(AppGlyph.HIDE_FROM_RECENTS)
                            },
                        )
                    }
                    item(key = "hide_module_launcher_icon") {
                        SwitchPreference(
                            checked = state.settings.hideModuleLauncherIconEnabled,
                            onCheckedChange = onHideModuleLauncherIconChange,
                            title =
                                I18n.get(Strings.UI_HIDE_MODULE_LAUNCHER_ICON_TITLE),
                            summary =
                                I18n.get(
                                    Strings.UI_HIDE_MODULE_LAUNCHER_ICON_SUMMARY,
                                ),
                            startAction = {
                                OEnhanceIcon(AppGlyph.HIDE_LAUNCHER_ICON)
                            },
                        )
                    }
                    item(key = "use_floating_bottom_bar") {
                        SwitchPreference(
                            checked = state.settings.useFloatingBottomBarEnabled,
                            onCheckedChange = onUseFloatingBottomBarChange,
                            title =
                                I18n.get(
                                    Strings.UI_USE_FLOATING_BOTTOM_BAR_TITLE,
                                ),
                            startAction = {
                                OEnhanceIcon(AppGlyph.FLOATING_WINDOW)
                            },
                        )
                    }
                    item(key = "verbose_log") {
                        SwitchPreference(
                            checked = state.settings.verboseLogEnabled,
                            onCheckedChange = onVerboseLogEnabledChange,
                            title = I18n.get(Strings.UI_VERBOSE_LOG_TITLE),
                            summary = I18n.get(Strings.UI_VERBOSE_LOG_SUMMARY),
                            startAction = {
                                OEnhanceIcon(AppGlyph.VERBOSE_LOG)
                            },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(COUILayoutGrid.GutterExpanded))
                PreferenceCategory(title = I18n.get(Strings.UI_SETTINGS_BACKUP_CATEGORY))
                SectionCard {
                    item(key = "export_settings") {
                        BasicComponent(
                            onClick = onExportSettings,
                            startAction = {
                                OEnhanceIcon(AppGlyph.SETTINGS_EXPORT)
                            },
                        ) {
                            Text(
                                text = I18n.get(Strings.UI_SETTINGS_EXPORT_TITLE),
                                style = COUITheme.textStyles.headlineXS,
                                color = COUITheme.colorScheme.labelPrimary,
                            )
                            Text(
                                text = I18n.get(Strings.UI_SETTINGS_EXPORT_SUMMARY),
                                style = COUITheme.textStyles.bodyS,
                                color = COUITheme.colorScheme.labelSecondary,
                            )
                        }
                    }
                    item(key = "import_settings") {
                        BasicComponent(
                            onClick = { showImportConfirm = true },
                            startAction = {
                                OEnhanceIcon(AppGlyph.SETTINGS_IMPORT)
                            },
                        ) {
                            Text(
                                text = I18n.get(Strings.UI_SETTINGS_IMPORT_TITLE),
                                style = COUITheme.textStyles.headlineXS,
                                color = COUITheme.colorScheme.labelPrimary,
                            )
                            Text(
                                text = I18n.get(Strings.UI_SETTINGS_IMPORT_SUMMARY),
                                style = COUITheme.textStyles.bodyS,
                                color = COUITheme.colorScheme.labelSecondary,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(COUILayoutGrid.GutterExpanded))
            }
        }
    }
    ConfirmationDialog(
        show = showImportConfirm,
        title = I18n.get(Strings.UI_SETTINGS_IMPORT_CONFIRM_TITLE),
        summary = I18n.get(Strings.UI_SETTINGS_IMPORT_CONFIRM_SUMMARY),
        confirmText = I18n.get(Strings.UI_SETTINGS_IMPORT_CONFIRM_ACTION),
        destructive = true,
        onDismissRequest = { showImportConfirm = false },
        onConfirm = {
            showImportConfirm = false
            onImportSettings()
        },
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

@Composable
private fun PercentSliderPreference(
    value: Int,
    min: Int,
    max: Int,
    step: Int,
    defaultValue: Int,
    title: String,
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
    val selectedIndex = AccentColor.entries.indexOf(current)
    OverlayDropdownPreference(
        entry =
            DropdownEntry(
                items =
                    AccentColor.entries.mapIndexed { index, color ->
                        DropdownItem(
                            text = I18n.get(color.titleKey()),
                            selected = index == selectedIndex,
                            onClick = {
                                onValueChange(color)
                            },
                            icon = { modifier ->
                                OEnhanceColorSwatch(
                                    color =
                                        accentPreviewColor(
                                            color.toDesignSystemAccentColor(),
                                        ),
                                    modifier = modifier,
                                )
                            },
                        )
                    },
            ),
        title = I18n.get(Strings.UI_ACCENT_COLOR_TITLE),
        startAction = {
            OEnhanceColorSwatch(
                color = accentPreviewColor(current.toDesignSystemAccentColor()),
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
