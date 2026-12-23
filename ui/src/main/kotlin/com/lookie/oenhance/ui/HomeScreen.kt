package com.lookie.oenhance.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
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
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.MarqueeText
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TopTips
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.basic.ArrowRight
import io.github.suqi8.coui.kmp.preference.AppInfoPreference
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.COUIRoundCorner
import io.github.suqi8.coui.kmp.utils.COUILayoutGrid
import io.github.suqi8.coui.kmp.utils.PressFeedbackType
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic

@Composable
fun HomeScreen(
    state: DashboardSnapshot,
    moduleActive: Boolean?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val colors = COUITheme.colorScheme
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
    val statusSummaryColor =
        if (moduleActive == true) {
            colors.primary
        } else {
            colors.labelSecondary
        }
    val enabledCount = state.enabledFeatureCount
    val availableCount = state.availableFeatureCount
    val pendingFeatureCount = (availableCount - enabledCount).coerceAtLeast(0)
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
    val runtime = state.moduleRuntime
    val frameworkName =
        listOf(runtime.frameworkName, runtime.frameworkVersion)
            .filter { value ->
                value.isNotBlank() &&
                    !value.equals("unknown", ignoreCase = true) &&
                    !value.equals("unsupported", ignoreCase = true)
            }
            .joinToString(" ")
            .ifBlank { unknown }
    val frameworkApi =
        runtime.frameworkApiVersion
            .takeIf { api -> api >= 0 }
            ?.let { api -> "API $api" }
    val frameworkStatus =
        when {
            !runtime.available -> unknown
            runtime.moduleActive -> I18n.get(Strings.UI_MODULE_ENABLED)
            else -> I18n.get(Strings.UI_MODULE_DISABLED)
        }
    val channelMismatch =
        runtime.channelVersionMismatchPackages
            .takeIf { packages -> packages.isNotEmpty() }
            ?.let { packages ->
                I18n.format(
                    Strings.UI_HOOK_FRAMEWORK_CHANNEL_MISMATCH,
                    "count" to packages.size.toString(),
                )
            }
    val frameworkSummary =
        if (!runtime.available) {
            unknown
        } else {
            listOfNotNull(
                frameworkName,
                frameworkApi,
                frameworkStatus,
                channelMismatch,
            ).joinToString(" · ")
        }

    OEnhancePageScaffold(
        modifier = modifier,
        topBar = { material ->
            OEnhanceTopAppBar(
                title = I18n.get(Strings.APP_NAME),
                subtitle = I18n.get(Strings.APP_MODULE_DESCRIPTION),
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
                        .padding(
                            top = COUILayoutGrid.GutterExpanded,
                            bottom = COUILayoutGrid.MarginLarge,
                        )
                        .padding(bottom = LocalAppBottomInset.current),
            ) {
                TopTips(
                    title = statusLabel,
                    text = statusSummary,
                    visible = moduleActive != true,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = COUILayoutGrid.CardMarginHorizontal,
                            )
                            .padding(
                                bottom = COUILayoutGrid.CardMarginHorizontal,
                            ),
                )
                HomeOverviewCards(
                    statusTitle = statusLabel,
                    statusSummary = statusSummary,
                    statusGlyph =
                        if (moduleActive == false) {
                            AppGlyph.MODULE_STATUS_OFF
                        } else {
                            AppGlyph.MODULE_STATUS
                        },
                    statusColor = statusColor,
                    statusSummaryColor = statusSummaryColor,
                    enabledCount = enabledCount,
                    enabledSummaryColor =
                        if (moduleActive == true && enabledCount > 0) {
                            colors.primary
                        } else {
                            colors.labelSecondary
                        },
                    pendingCount = pendingFeatureCount,
                    pendingSummaryColor =
                        if (moduleActive == true && pendingFeatureCount == 0) {
                            colors.primary
                        } else {
                            colors.labelSecondary
                        },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = COUILayoutGrid.CardMarginHorizontal,
                            )
                            .padding(
                                bottom = COUILayoutGrid.CardMarginHorizontal,
                            ),
                )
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
                PreferenceCategory(title = I18n.get(Strings.UI_ABOUT))
                AppInfoPreference(
                    appName = I18n.get(Strings.APP_NAME),
                    appVersion =
                        platform.appVersion.ifBlank {
                            unknown
                        },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal =
                                    COUILayoutGrid.CardMarginHorizontal,
                            ),
                )
                SectionCard {
                    item(key = "hook_framework") {
                        PlatformInfoRow(
                            glyph = AppGlyph.MODULE_STATUS,
                            title = I18n.get(Strings.UI_HOOK_FRAMEWORK_TITLE),
                            summary = frameworkSummary,
                        )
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

@Composable
private fun HomeOverviewCards(
    statusTitle: String,
    statusSummary: String,
    statusGlyph: AppGlyph,
    statusColor: Color,
    statusSummaryColor: Color,
    enabledCount: Int,
    enabledSummaryColor: Color,
    pendingCount: Int,
    pendingSummaryColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(CARD_GAP),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = COUIRoundCorner.XXL,
            insideMargin = PaddingValues(20.dp),
            pressFeedbackType = PressFeedbackType.Tilt,
            onClick = {},
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OEnhanceIcon(
                    glyph = statusGlyph,
                    tint = statusColor,
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = statusTitle,
                        style = COUITheme.textStyles.headlineXS,
                        color = COUITheme.colorScheme.labelPrimary,
                    )
                    Text(
                        text = statusSummary,
                        modifier = Modifier.padding(top = 3.dp),
                        style = COUITheme.textStyles.bodyXS,
                        color = statusSummaryColor,
                    )
                }
            }
        }
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(CARD_GAP),
        ) {
            SmallOverviewCard(
                title = I18n.get(Strings.UI_HOME_ENABLED_FEATURES_TITLE),
                summary =
                    I18n.format(
                        Strings.UI_HOME_ENABLED_FEATURES_SUMMARY,
                        "count" to enabledCount.toString(),
                    ),
                glyph = AppGlyph.FEATURE_ENABLED,
                summaryColor = enabledSummaryColor,
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            )
            SmallOverviewCard(
                title = I18n.get(Strings.UI_HOME_PENDING_FEATURES_TITLE),
                summary =
                    I18n.format(
                        Strings.UI_HOME_PENDING_FEATURES_SUMMARY,
                        "count" to pendingCount.toString(),
                    ),
                glyph = AppGlyph.FEATURE_PENDING,
                summaryColor = pendingSummaryColor,
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun SmallOverviewCard(
    title: String,
    summary: String,
    glyph: AppGlyph,
    summaryColor: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        cornerRadius = COUIRoundCorner.XXL,
        insideMargin = PaddingValues(16.dp),
        pressFeedbackType = PressFeedbackType.Tilt,
        onClick = {},
    ) {
        OEnhanceIcon(glyph = glyph)
        Text(
            text = title,
            modifier = Modifier.padding(top = 12.dp),
            style = COUITheme.textStyles.headlineXS,
            color = COUITheme.colorScheme.labelPrimary,
        )
        Text(
            text = summary,
            modifier = Modifier.padding(top = 4.dp),
            style = COUITheme.textStyles.bodyXS,
            color = summaryColor,
        )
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

private val CARD_GAP = 16.dp

private const val REPOSITORY_URL =
    "https://github.com/lo0kie/OEnhance-lsposed"
