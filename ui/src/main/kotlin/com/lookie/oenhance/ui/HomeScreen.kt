package com.lookie.oenhance.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.lookie.oenhance.contract.DashboardSnapshot
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.designsystem.AppGlyph
import com.lookie.oenhance.designsystem.OEnhanceIcon
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.MarqueeText
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TopAppBar
import io.github.suqi8.coui.kmp.blur.TopAppBarGlow
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.LocalPanelMaterialBlur
import io.github.suqi8.coui.kmp.effect.LocalPopupMaterialBlur
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.COUILayoutGrid
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic

@Composable
fun HomeScreen(
    state: DashboardSnapshot,
    moduleActive: Boolean?,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val colors = COUITheme.colorScheme
    val backdrop = rememberPageBackdrop()
    val materialBackdrop = rememberMaterialBackdropProvider(backdrop)
    val popupBlur = rememberPopupMaterialBlur(backdrop)
    val scrollBehavior = COUIScrollBehavior()
    val platform = state.platform
    val unknown = I18n.get(Strings.UI_UNKNOWN)
    val statusColor =
        when (moduleActive) {
            true -> colors.primary
            false -> colors.labelTertiary
            null -> colors.labelSecondary
        }
    val statusLabel =
        when (moduleActive) {
            true -> I18n.get(Strings.UI_MODULE_ENABLED)
            false -> I18n.get(Strings.UI_MODULE_DISABLED)
            null -> I18n.get(Strings.UI_MODULE_CHECKING)
        }
    val statusSummary =
        when (moduleActive) {
            true -> I18n.get(Strings.UI_MODULE_ENABLED_SUMMARY)
            false -> I18n.get(Strings.UI_MODULE_DISABLED_TIP)
            null -> I18n.get(Strings.UI_MODULE_CHECKING_SUMMARY)
        }
    val enabledCount = state.enabledFeatureCount
    val availableCount = state.availableFeatureCount
    val pendingFeatureCount = (availableCount - enabledCount).coerceAtLeast(0)
    val featureReminderSummary =
        when {
            moduleActive == false -> I18n.get(Strings.UI_FEATURE_REMINDER_MODULE_INACTIVE)
            moduleActive == null -> I18n.get(Strings.UI_FEATURE_REMINDER_CHECKING)
            pendingFeatureCount > 0 ->
                I18n.format(
                    Strings.UI_FEATURE_REMINDER_PENDING_SUMMARY,
                    "count" to pendingFeatureCount.toString(),
                )
            else -> I18n.get(Strings.UI_FEATURE_REMINDER_ALL_ENABLED)
        }
    val featureReminderLabel =
        when {
            moduleActive == false ->
                I18n.get(Strings.UI_FEATURE_REMINDER_VALUE_MODULE_INACTIVE)
            moduleActive == null -> I18n.get(Strings.UI_MODULE_CHECKING)
            pendingFeatureCount > 0 ->
                I18n.format(
                    Strings.UI_FEATURE_REMINDER_PENDING_VALUE,
                    "count" to pendingFeatureCount.toString(),
                )
            else -> I18n.get(Strings.UI_FEATURE_REMINDER_VALUE_ALL_ENABLED)
        }
    val featureReminderColor =
        when {
            moduleActive != true -> statusColor
            pendingFeatureCount == 0 -> colors.primary
            else -> colors.labelSecondary
        }
    val deviceModel =
        listOf(platform.manufacturer, platform.model)
            .filter(String::isNotBlank)
            .joinToString(" ")
            .ifBlank { unknown }
    val systemVersion =
        I18n.format(
            Strings.UI_SYSTEM_VERSION_VALUE,
            "android" to platform.androidVersion.ifBlank { unknown },
            "sdk" to platform.sdkInt.toString(),
        )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets =
            WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
            ),
        topBar = {
            CompositionLocalProvider(LocalMaterialBackdrop provides materialBackdrop) {
                TopAppBar(
                    title = I18n.get(Strings.APP_NAME),
                    subtitle = I18n.get(Strings.APP_MODULE_DESCRIPTION),
                    hideSubtitleOnCollapse = false,
                    color =
                        if (backdrop != null) {
                            Color.Transparent
                        } else {
                            colors.backgroundWithCard
                        },
                    largeTitle = I18n.get(Strings.APP_NAME),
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
                        PreferenceCategory(title = I18n.get(Strings.UI_HOME_OVERVIEW))
                        SectionCard {
                            item(key = "module_status") {
                                BasicComponent(
                                    title = I18n.get(Strings.UI_MODULE_STATUS_TITLE),
                                    summary = statusSummary,
                                    startAction = {
                                        OEnhanceIcon(
                                            glyph =
                                                if (moduleActive == false) {
                                                    AppGlyph.MODULE_STATUS_OFF
                                                } else {
                                                    AppGlyph.MODULE_STATUS
                                                },
                                            tint = statusColor,
                                        )
                                    },
                                    endActions = {
                                        Text(
                                            text = statusLabel,
                                            style = COUITheme.textStyles.bodyM,
                                            color = statusColor,
                                        )
                                    },
                                )
                            }
                            item(key = "feature_reminder") {
                                BasicComponent(
                                    title = I18n.get(Strings.UI_FEATURE_REMINDER_TITLE),
                                    summary = featureReminderSummary,
                                    startAction = {
                                        OEnhanceIcon(AppGlyph.FEATURES)
                                    },
                                    endActions = {
                                        Text(
                                            text = featureReminderLabel,
                                            style = COUITheme.textStyles.bodyM,
                                            color = featureReminderColor,
                                        )
                                    },
                                )
                            }
                        }

                        PreferenceCategory(title = I18n.get(Strings.UI_PLATFORM_TITLE))
                        SectionCard {
                            item(key = "device_model") {
                                PlatformInfoRow(
                                    glyph = AppGlyph.DEVICE,
                                    title = I18n.get(Strings.UI_DEVICE_MODEL_TITLE),
                                    summary = deviceModel,
                                )
                            }
                            item(key = "system_version") {
                                PlatformInfoRow(
                                    glyph = AppGlyph.VERSION,
                                    title = I18n.get(Strings.UI_SYSTEM_VERSION_TITLE),
                                    summary = systemVersion,
                                )
                            }
                            item(key = "build_version") {
                                PlatformInfoRow(
                                    glyph = AppGlyph.DEVICE,
                                    title = I18n.get(Strings.UI_BUILD_VERSION_TITLE),
                                    summary = platform.displayId.ifBlank { unknown },
                                )
                            }
                            item(key = "kernel_version") {
                                PlatformInfoRow(
                                    glyph = AppGlyph.RECENT_MEMORY_INFO,
                                    title = I18n.get(Strings.UI_KERNEL_VERSION_TITLE),
                                    summary = platform.kernelVersion.ifBlank { unknown },
                                )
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
private fun PlatformInfoRow(
    glyph: AppGlyph,
    title: String,
    summary: String,
) {
    BasicComponent(
        startAction = {
            OEnhanceIcon(glyph)
        },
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
