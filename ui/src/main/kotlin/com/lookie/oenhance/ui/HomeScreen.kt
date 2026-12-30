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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.lookie.oenhance.contract.DashboardSnapshot
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.LsposedScope
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.designsystem.AppGlyph
import com.lookie.oenhance.designsystem.OEnhanceIcon
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.DropdownEntry
import io.github.suqi8.coui.kmp.basic.DropdownDefaults
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.MarqueeText
import io.github.suqi8.coui.kmp.basic.PullToRefresh
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.basic.ArrowRight
import io.github.suqi8.coui.kmp.icon.basic.More
import io.github.suqi8.coui.kmp.popup.OverlayDropdownPopup
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.LocalContentColor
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
    updateCheckInProgress: Boolean = false,
    onCheckForUpdates: () -> Unit = {},
    onOpenScopePage: () -> Unit = {},
    onOpenFeaturesPage: () -> Unit = {},
    hasPendingChanges: Boolean = false,
    onRequestReset: () -> Unit = {},
    onRequestRestartScopeApps: () -> Unit = {},
    onExportLogs: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val colors = COUITheme.colorScheme
    val scrollBehavior = COUIScrollBehavior()
    var menuExpanded by remember { mutableStateOf(false) }
    val menuEnabled = moduleActive == true
    LaunchedEffect(menuEnabled) {
        if (!menuEnabled) {
            menuExpanded = false
        }
    }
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
    val scopeIdentifiers =
        remember(state.scopePackages) {
            LsposedScope.entries
                .map { scope -> scope.identifier }
                .toSet()
        }
    val selectedScopeCount =
        remember(state.scopePackages, scopeIdentifiers) {
            state.scopePackages.count { packageName -> packageName in scopeIdentifiers }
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
            "sdk" to
                platform.sdkInt
                    .takeIf { sdk -> sdk > 0 }
                    ?.toString()
                    .orEmpty()
                    .ifBlank { unknown },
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
                channelMismatch,
            ).joinToString(" · ")
        }

    OEnhancePageScaffold(
        modifier = modifier,
        topBar = { material ->
            OEnhanceTopAppBar(
                title = I18n.get(Strings.APP_NAME),
                subtitle = platform.appVersion.ifBlank { unknown },
                scrollBehavior = scrollBehavior,
                material = material,
                actions = {
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            enabled = menuEnabled,
                            material = menuEnabled,
                        ) {
                            Icon(
                                imageVector = COUIIcons.Basic.More,
                                contentDescription = I18n.get(Strings.UI_MORE_OPTIONS),
                                tint =
                                    if (menuEnabled) {
                                        LocalContentColor.current
                                    } else {
                                        colors.disabledNeutral
                                    },
                            )
                        }
                        OverlayDropdownPopup(
                            entry =
                                DropdownEntry(
                                    items =
                                        listOf(
                                            DropdownItem(
                                                text = I18n.get(Strings.UI_RESET),
                                                enabled = hasPendingChanges,
                                                onClick = onRequestReset,
                                            ),
                                            DropdownItem(
                                                text = I18n.get(Strings.UI_RESTART_SCOPE_APPS),
                                                onClick = onRequestRestartScopeApps,
                                            ),
                                            DropdownItem(
                                                text = I18n.get(Strings.UI_EXPORT_LOGS),
                                                onClick = onExportLogs,
                                            ),
                                        ),
                                ),
                            show = menuExpanded && menuEnabled,
                            onDismiss = { menuExpanded = false },
                            onDismissFinished = { menuExpanded = false },
                            maxHeight = null,
                            dropdownColors = DropdownDefaults.dropdownColors(),
                            renderInRootScaffold = true,
                            collapseOnSelection = true,
                        )
                    }
                },
            )
        },
    ) { paddingValues, _ ->
        PullToRefresh(
            isRefreshing = updateCheckInProgress,
            onRefresh = onCheckForUpdates,
            modifier = Modifier.fillMaxSize(),
            contentPadding = paddingValues,
            topAppBarScrollBehavior = scrollBehavior,
            refreshTexts =
                listOf(
                    I18n.get(Strings.UI_PULL_REFRESH_CHECK_UPDATE_PULL),
                    I18n.get(Strings.UI_PULL_REFRESH_CHECK_UPDATE_RELEASE),
                    I18n.get(Strings.UI_PULL_REFRESH_CHECK_UPDATE_REFRESHING),
                    I18n.get(Strings.UI_PULL_REFRESH_CHECK_UPDATE_DONE),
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
                        .padding(bottom = LocalAppBottomInset.current),
            ) {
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
                    availableCount = availableCount,
                    enabledSummaryColor =
                        if (moduleActive == true && enabledCount > 0) {
                            colors.primary
                        } else {
                            colors.labelSecondary
                        },
                    selectedScopeCount = selectedScopeCount,
                    totalScopeCount = LsposedScope.entries.size,
                    pendingSummaryColor =
                        if (moduleActive == true && selectedScopeCount == LsposedScope.entries.size) {
                            colors.primary
                        } else {
                            colors.labelSecondary
                        },
                    onOpenScopePage = onOpenScopePage,
                    onOpenFeaturesPage = onOpenFeaturesPage,
                    cardsEnabled = moduleActive == true,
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
                SectionCard {
                    item(key = "hook_framework") {
                        PlatformInfoRow(
                            glyph = AppGlyph.HOOK_FRAMEWORK,
                            title = I18n.get(Strings.UI_HOOK_FRAMEWORK_TITLE),
                            summary = frameworkSummary,
                        )
                    }
                    item(key = "check_update") {
                        BasicComponent(
                            title = I18n.get(Strings.UI_UPDATE_CHECK_TITLE),
                            summary =
                                if (updateCheckInProgress) {
                                    I18n.get(Strings.UI_UPDATE_CHECKING)
                                } else {
                                    I18n.format(
                                        Strings.UI_UPDATE_CHECK_SUMMARY,
                                        "version" to platform.appVersion.ifBlank { unknown },
                                    )
                                },
                            startAction = {
                                OEnhanceIcon(
                                    glyph = AppGlyph.UPDATE,
                                    enabled = !updateCheckInProgress,
                                )
                            },
                            enabled = !updateCheckInProgress,
                            onClick = onCheckForUpdates,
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
            }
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
    availableCount: Int,
    enabledSummaryColor: Color,
    selectedScopeCount: Int,
    totalScopeCount: Int,
    pendingSummaryColor: Color,
    onOpenScopePage: () -> Unit,
    onOpenFeaturesPage: () -> Unit,
    cardsEnabled: Boolean,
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
            pressFeedbackType =
                if (cardsEnabled) PressFeedbackType.Tilt else PressFeedbackType.None,
            showIndication = cardsEnabled,
            onClick = if (cardsEnabled) ({}) else null,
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
                        "enabled" to enabledCount.toString(),
                        "total" to availableCount.toString(),
                    ),
                glyph = AppGlyph.FEATURE_ENABLED,
                summaryColor = enabledSummaryColor,
                enabled = cardsEnabled,
                onClick = onOpenFeaturesPage,
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            )
            SmallOverviewCard(
                title = I18n.get(Strings.UI_HOME_SCOPE_COUNT_TITLE),
                summary =
                    I18n.format(
                        Strings.UI_HOME_SCOPE_COUNT_SUMMARY,
                        "selected" to selectedScopeCount.toString(),
                        "total" to totalScopeCount.toString(),
                    ),
                glyph = AppGlyph.SCOPE_COUNT,
                summaryColor = pendingSummaryColor,
                enabled = cardsEnabled,
                onClick = onOpenScopePage,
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
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        cornerRadius = COUIRoundCorner.XXL,
        insideMargin = PaddingValues(16.dp),
        pressFeedbackType =
            if (enabled) PressFeedbackType.Tilt else PressFeedbackType.None,
        showIndication = enabled,
        onClick = if (enabled) onClick else null,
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
