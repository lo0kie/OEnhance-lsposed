package com.lookie.oenhance.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.lookie.oenhance.contract.DashboardSnapshot
import com.lookie.oenhance.contract.AppSelectionMode
import com.lookie.oenhance.contract.DEFAULT_STATUS_BAR_ICON_ORDER
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.FeatureAvailability
import com.lookie.oenhance.contract.FeatureCategory
import com.lookie.oenhance.contract.FeatureDefinition
import com.lookie.oenhance.contract.FeatureDestination
import com.lookie.oenhance.contract.HideCarrierSurface
import com.lookie.oenhance.contract.HideDesktopTextTarget
import com.lookie.oenhance.contract.HideNotificationTarget
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.RemoveCountdownTarget
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.designsystem.AppGlyph
import com.lookie.oenhance.designsystem.OEnhanceIcon
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.CancelButton
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.EmptyState
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.InputField
import io.github.suqi8.coui.kmp.basic.SearchBar
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TopAppBar
import io.github.suqi8.coui.kmp.basic.TopTips
import io.github.suqi8.coui.kmp.basic.ToolbarFloatingSearchBar
import io.github.suqi8.coui.kmp.basic.ToolbarSearchAnchor
import io.github.suqi8.coui.kmp.basic.ToolbarSearchState
import io.github.suqi8.coui.kmp.basic.toolbarSearchEntry
import io.github.suqi8.coui.kmp.basic.toolbarSearchItem
import io.github.suqi8.coui.kmp.blur.TopAppBarGlow
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
import io.github.suqi8.coui.kmp.icon.basic.Search
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.preference.SwitchWithDividerPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.LocalContentColor
import io.github.suqi8.coui.kmp.utils.COUILayoutGrid
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic
import kotlinx.coroutines.flow.first

@Composable
fun DashboardScreen(
    state: DashboardSnapshot,
    moduleActive: Boolean?,
    searchState: ToolbarSearchState,
    queryState: State<String>,
    onQueryChange: (String) -> Unit,
    onFeatureEnabledChange: (EnhancementFeature, Boolean) -> Unit,
    onHideCarrierSurfacesChange: (Set<HideCarrierSurface>) -> Unit,
    onHideDesktopTextTargetsChange: (Set<HideDesktopTextTarget>) -> Unit,
    onHideNotificationTargetsChange: (Set<HideNotificationTarget>) -> Unit,
    onRemoveCountdownTargetsChange: (Set<RemoveCountdownTarget>) -> Unit,
    onNetworkSpeedIntervalChange: (Int) -> Unit,
    onFluidCloudAutoHideSecondsChange: (Int) -> Unit,
    supportedDestinations: Set<FeatureDestination>,
    onOpenFeatureDestination: (FeatureDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val query by queryState
    val scrollState = rememberScrollState()
    val colors = COUITheme.colorScheme
    val canScrollHeader = remember(searchState) { { !searchState.expanded } }
    val scrollBehavior = COUIScrollBehavior(canScroll = canScrollHeader)
    var headerOffsetBeforeSearch by rememberSaveable { mutableStateOf(0f) }
    var headerOffsetSaved by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(searchState.expanded) {
        if (searchState.expanded) {
            if (!headerOffsetSaved) {
                headerOffsetBeforeSearch = scrollBehavior.state.heightOffset
                headerOffsetSaved = true
            }
            val collapseLimit =
                snapshotFlow { scrollBehavior.state.heightOffsetLimit }
                    .first { limit -> limit > -Float.MAX_VALUE / 2f }
            if (collapseLimit < 0f) {
                animate(
                    initialValue = scrollBehavior.state.heightOffset,
                    targetValue = collapseLimit,
                    animationSpec = searchHeaderAnimationSpec(),
                ) { value, _ ->
                    scrollBehavior.state.heightOffset = value
                }
            }
        } else if (headerOffsetSaved) {
            animate(
                initialValue = scrollBehavior.state.heightOffset,
                targetValue = headerOffsetBeforeSearch,
                animationSpec = searchHeaderAnimationSpec(),
            ) { value, _ ->
                scrollBehavior.state.heightOffset = value
            }
            headerOffsetSaved = false
        }
    }
    val controlsEnabled = moduleActive == true
    val onSearchExpandedChange: (Boolean) -> Unit = { expanded ->
        if (controlsEnabled) {
            if (expanded) {
                searchState.expand()
            } else {
                onQueryChange("")
                searchState.collapse()
            }
        }
    }
    LaunchedEffect(controlsEnabled) {
        if (!controlsEnabled) {
            onQueryChange("")
            if (searchState.expanded) {
                searchState.collapse()
            }
        }
    }
    val featureSections =
        remember(state.features) {
            state.features
                .filter { definition -> definition.availability == FeatureAvailability.READY }
                .groupBy(FeatureDefinition::category)
                .toList()
        }
    val featureSearchTexts =
        remember(featureSections, I18n.currentLanguage) {
            buildMap<EnhancementFeature, List<String>> {
                featureSections.forEach { (_, definitions) ->
                    definitions.forEach { definition ->
                        val presentation = definition.feature.presentation()
                        put(
                            definition.feature,
                            listOf(
                                presentation.title,
                                presentation.summary.orEmpty(),
                                definition.feature.name,
                            ),
                        )
                    }
                }
            }
        }
    val matchingSections =
        remember(featureSections, featureSearchTexts, query) {
            val needle = query.trim()
            if (needle.isEmpty()) {
                featureSections
            } else {
                featureSections
                    .map { (category, definitions) ->
                        category to
                            definitions.filter { definition ->
                                featureSearchTexts[definition.feature].orEmpty().any { text ->
                                    text.contains(needle, ignoreCase = true)
                                }
                            }
                    }
                    .filter { (_, definitions) -> definitions.isNotEmpty() }
            }
        }
    val searchResultCount =
        remember(matchingSections) {
            matchingSections.sumOf { (_, definitions) -> definitions.size }
        }

    OEnhancePageScaffold(
        modifier = modifier,
        topBar = { material ->
            val backdrop = material.backdrop
            val fadedTitleColor =
                colors.labelPrimary.copy(
                    alpha = colors.labelPrimary.alpha * searchState.toolbarTitleAlpha,
                )
            val fadedSubtitleColor =
                colors.labelSecondaryVariant.copy(
                    alpha =
                        colors.labelSecondaryVariant.alpha *
                            searchState.toolbarTitleAlpha,
                )
            Box {
                ToolbarSearchAnchor(state = searchState) {
                    TopAppBar(
                        title = I18n.get(Strings.UI_FEATURES),
                        subtitle =
                            I18n.format(
                                Strings.UI_FEATURES_SUBTITLE,
                                "enabled" to state.enabledFeatureCount.toString(),
                                "total" to state.availableFeatureCount.toString(),
                            ),
                        subtitleColor = fadedSubtitleColor,
                        hideSubtitleOnCollapse = false,
                        color =
                            if (backdrop != null) {
                                Color.Transparent
                            } else {
                                colors.backgroundWithCard
                            },
                        titleColor = fadedTitleColor,
                        largeTitle = I18n.get(Strings.UI_FEATURES),
                        largeTitleColor = fadedTitleColor,
                        actions = {
                            IconButton(
                                onClick = { searchState.expand() },
                                modifier =
                                    if (controlsEnabled) {
                                        Modifier.toolbarSearchEntry(searchState)
                                    } else {
                                        Modifier.toolbarSearchItem(searchState)
                                    },
                                enabled = controlsEnabled,
                                material = controlsEnabled,
                            ) {
                                Icon(
                                    imageVector = COUIIcons.Basic.Search,
                                    contentDescription = I18n.get(Strings.UI_SEARCH_HINT),
                                    tint =
                                        if (controlsEnabled) {
                                            LocalContentColor.current
                                        } else {
                                            colors.disabledNeutral
                                        },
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
                if (controlsEnabled) {
                    ToolbarFloatingSearchBar(
                        state = searchState,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
                    ) {
                        SearchBar(
                            inputField = {
                                InputField(
                                    query = query,
                                    onQueryChange = onQueryChange,
                                    onSearch = {},
                                    expanded = searchState.expanded,
                                    onExpandedChange = onSearchExpandedChange,
                                    label = I18n.get(Strings.UI_SEARCH_HINT),
                                )
                            },
                            onExpandedChange = onSearchExpandedChange,
                            modifier = Modifier.fillMaxWidth(),
                            expanded = searchState.expanded,
                            outsideEndAction = {
                                CancelButton(
                                    onClick = { onSearchExpandedChange(false) },
                                    text = I18n.get(Strings.UI_SEARCH_CANCEL),
                                )
                            },
                        ) {}
                    }
                }
            }
        },
    ) { paddingValues, _ ->
        if (!searchState.expanded || query.isBlank()) {
            DashboardContent(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .scrollEndHaptic()
                        .overScrollVertical()
                        .then(
                            if (searchState.expanded) {
                                Modifier
                            } else {
                                Modifier.nestedScroll(
                                    scrollBehavior.nestedScrollConnection,
                                )
                            },
                        )
                        .verticalScroll(
                            state = scrollState,
                            flingBehavior = rememberCOUIFlingBehavior(),
                        ),
                state = state,
                sections = featureSections,
                moduleActive = moduleActive,
                onFeatureEnabledChange = onFeatureEnabledChange,
                onHideCarrierSurfacesChange = onHideCarrierSurfacesChange,
                onHideDesktopTextTargetsChange = onHideDesktopTextTargetsChange,
                onHideNotificationTargetsChange = onHideNotificationTargetsChange,
                onRemoveCountdownTargetsChange = onRemoveCountdownTargetsChange,
                onNetworkSpeedIntervalChange = onNetworkSpeedIntervalChange,
                onFluidCloudAutoHideSecondsChange = onFluidCloudAutoHideSecondsChange,
                supportedDestinations = supportedDestinations,
                onOpenFeatureDestination = onOpenFeatureDestination,
                contentPadding = paddingValues,
            )
        }
        if (searchState.expanded && query.isNotBlank()) {
            if (matchingSections.isEmpty()) {
                EmptyState(
                    title = I18n.get(Strings.UI_SEARCH_EMPTY),
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                    illustration = {
                        OEnhanceIcon(
                            glyph = AppGlyph.SEARCH_EMPTY,
                            size = 64.dp,
                            tint = colors.labelSecondaryVariant,
                        )
                    },
                )
            } else {
                DashboardContent(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .scrollEndHaptic()
                            .overScrollVertical()
                            .verticalScroll(
                                rememberScrollState(),
                                flingBehavior = rememberCOUIFlingBehavior(),
                            ),
                    state = state,
                    sections = matchingSections,
                    moduleActive = moduleActive,
                    onFeatureEnabledChange = onFeatureEnabledChange,
                    onHideCarrierSurfacesChange = onHideCarrierSurfacesChange,
                    onHideDesktopTextTargetsChange = onHideDesktopTextTargetsChange,
                    onHideNotificationTargetsChange = onHideNotificationTargetsChange,
                    onRemoveCountdownTargetsChange = onRemoveCountdownTargetsChange,
                    onNetworkSpeedIntervalChange = onNetworkSpeedIntervalChange,
                    onFluidCloudAutoHideSecondsChange = onFluidCloudAutoHideSecondsChange,
                    supportedDestinations = supportedDestinations,
                    onOpenFeatureDestination = onOpenFeatureDestination,
                    contentPadding = paddingValues,
                    searchResultCount = searchResultCount,
                )
            }
        }
    }
}
@Composable
private fun DashboardContent(
    state: DashboardSnapshot,
    sections: List<Pair<FeatureCategory, List<FeatureDefinition>>>,
    moduleActive: Boolean?,
    onFeatureEnabledChange: (EnhancementFeature, Boolean) -> Unit,
    onHideCarrierSurfacesChange: (Set<HideCarrierSurface>) -> Unit,
    onHideDesktopTextTargetsChange: (Set<HideDesktopTextTarget>) -> Unit,
    onHideNotificationTargetsChange: (Set<HideNotificationTarget>) -> Unit,
    onRemoveCountdownTargetsChange: (Set<RemoveCountdownTarget>) -> Unit,
    onNetworkSpeedIntervalChange: (Int) -> Unit,
    onFluidCloudAutoHideSecondsChange: (Int) -> Unit,
    supportedDestinations: Set<FeatureDestination>,
    onOpenFeatureDestination: (FeatureDestination) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    searchResultCount: Int? = null,
) {
    val controlsEnabled = moduleActive == true
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(contentPadding)
                .padding(bottom = LocalAppBottomInset.current),
    ) {
        TopTips(
            text = I18n.get(Strings.UI_MODULE_DISABLED_TIP),
            visible = moduleActive == false,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = COUILayoutGrid.CardMarginHorizontal)
                    .padding(bottom = COUILayoutGrid.CardMarginHorizontal),
        )
        if (searchResultCount != null) {
            TopTips(
                title = I18n.get(Strings.UI_SEARCH_RESULTS),
                text =
                    I18n.format(
                        Strings.UI_SEARCH_RESULTS_SUMMARY,
                        "count" to searchResultCount.toString(),
                    ),
                visible = true,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = COUILayoutGrid.CardMarginHorizontal)
                        .padding(bottom = COUILayoutGrid.CardMarginHorizontal),
            )
        }

        sections.forEach { (category, features) ->
            PreferenceCategory(title = category.title())
            SectionCard {
                features.forEach { definition ->
                    item(key = definition.feature) {
                        FeatureRow(
                            definition = definition,
                            settings = state.settings,
                            controlsEnabled = controlsEnabled,
                            onFeatureEnabledChange = onFeatureEnabledChange,
                            onHideCarrierSurfacesChange =
                                onHideCarrierSurfacesChange,
                            onHideDesktopTextTargetsChange =
                                onHideDesktopTextTargetsChange,
                            onHideNotificationTargetsChange =
                                onHideNotificationTargetsChange,
                            onRemoveCountdownTargetsChange =
                                onRemoveCountdownTargetsChange,
                            onFluidCloudAutoHideSecondsChange = onFluidCloudAutoHideSecondsChange,
                            onNetworkSpeedIntervalChange =
                                onNetworkSpeedIntervalChange,
                            supportedDestinations = supportedDestinations,
                            onOpenFeatureDestination = onOpenFeatureDestination,
                        )
                    }
                }
            }
        }

    }
}

private fun searchHeaderAnimationSpec() =
    spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
        visibilityThreshold = 0.5f,
    )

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
private fun FeatureRow(
    definition: FeatureDefinition,
    settings: EnhancementSettings,
    controlsEnabled: Boolean,
    onFeatureEnabledChange: (EnhancementFeature, Boolean) -> Unit,
    onHideCarrierSurfacesChange: (Set<HideCarrierSurface>) -> Unit,
    onHideDesktopTextTargetsChange: (Set<HideDesktopTextTarget>) -> Unit,
    onHideNotificationTargetsChange: (Set<HideNotificationTarget>) -> Unit,
    onRemoveCountdownTargetsChange: (Set<RemoveCountdownTarget>) -> Unit,
    onNetworkSpeedIntervalChange: (Int) -> Unit,
    onFluidCloudAutoHideSecondsChange: (Int) -> Unit,
    supportedDestinations: Set<FeatureDestination>,
    onOpenFeatureDestination: (FeatureDestination) -> Unit,
) {
    val presentation = definition.feature.presentation()
    var showHideCarrierSurfaceDialog by rememberSaveable { mutableStateOf(false) }
    var showHideDesktopTextDialog by rememberSaveable { mutableStateOf(false) }
    var showHideNotificationDialog by rememberSaveable { mutableStateOf(false) }
    var showRemoveCountdownDialog by rememberSaveable { mutableStateOf(false) }
    var showNetworkSpeedIntervalDialog by rememberSaveable { mutableStateOf(false) }
    var showFluidCloudAutoHideDialog by rememberSaveable { mutableStateOf(false) }
    var showUpstreamReferenceDialog by rememberSaveable { mutableStateOf(false) }
    if (definition.availability == FeatureAvailability.READY) {
        val destination =
            definition.destination?.takeIf { target ->
                target in supportedDestinations
            }
        if (definition.hasInlineSwitch && destination != null) {
            SwitchWithDividerPreference(
                checked = settings.isFeatureEnabled(definition.feature),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        onFeatureEnabledChange(definition.feature, enabled)
                    }
                },
                title = presentation.title,
                summary =
                    buildString {
                    presentation.summary?.let { summary ->
                        append(summary)
                        append(' ')
                    }
                    if (definition.feature == EnhancementFeature.STATUS_BAR_ICON_SORT) {
                        val adjustedCount =
                            settings.statusBarIconMovedSlots.count { slot ->
                                val index = settings.statusBarIconOrder.indexOf(slot)
                                index >= 0 &&
                                    DEFAULT_STATUS_BAR_ICON_ORDER.indexOf(slot) != index
                            }
                        append(
                            I18n.format(
                                Strings.FEATURE_STATUS_BAR_ICON_SORT_SUMMARY,
                                "count" to adjustedCount.toString(),
                            ),
                        )
                    }
                    definition.destination?.appSelectionKey()?.let { key ->
                            append(
                                when (settings.selectionMode(key)) {
                                    AppSelectionMode.ALL_APPS ->
                                        I18n.get(Strings.UI_APP_SCOPE_SUMMARY_ALL)
                                    AppSelectionMode.SELECTED_APPS ->
                                        I18n.format(
                                            Strings.UI_APP_SCOPE_SUMMARY_SELECTED,
                                            "count" to
                                                settings.appSelections(key).size.toString(),
                                        )
                                },
                            )
                        }
                    }.ifEmpty { null },
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        onOpenFeatureDestination(destination)
                    }
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.NETWORK_SPEED_REFRESH_1S) {
            SwitchWithDividerPreference(
                checked = settings.isFeatureEnabled(definition.feature),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        onFeatureEnabledChange(definition.feature, enabled)
                    }
                },
                title = presentation.title,
                summary =
                    I18n.format(
                        Strings.NETWORK_SPEED_INTERVAL_ROW_SUMMARY,
                        "ms" to settings.networkSpeedRefreshIntervalMs.toString(),
                    ),
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showNetworkSpeedIntervalDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showNetworkSpeedIntervalDialog = false
                }
            }
            NetworkSpeedIntervalDialog(
                show = showNetworkSpeedIntervalDialog,
                title = presentation.title,
                currentIntervalMs = settings.networkSpeedRefreshIntervalMs,
                onDismissRequest = {
                    showNetworkSpeedIntervalDialog = false
                },
                onConfirm = { intervalMs ->
                    showNetworkSpeedIntervalDialog = false
                    if (controlsEnabled) {
                        onNetworkSpeedIntervalChange(intervalMs)
                        if (!settings.isFeatureEnabled(definition.feature)) {
                            onFeatureEnabledChange(definition.feature, true)
                        }
                    }
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.FLUID_CLOUD_AUTO_HIDE) {
            SwitchWithDividerPreference(
                checked = settings.isFeatureEnabled(definition.feature),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        onFeatureEnabledChange(definition.feature, enabled)
                    }
                },
                title = presentation.title,
                summary =
                    I18n.format(
                        Strings.FLUID_CLOUD_AUTO_HIDE_SECONDS_ROW_SUMMARY,
                        "seconds" to settings.fluidCloudAutoHideSeconds.toString(),
                    ),
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showFluidCloudAutoHideDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showFluidCloudAutoHideDialog = false
                }
            }
            FluidCloudAutoHideDialog(
                show = showFluidCloudAutoHideDialog,
                title = presentation.title,
                currentSeconds = settings.fluidCloudAutoHideSeconds,
                onDismissRequest = {
                    showFluidCloudAutoHideDialog = false
                },
                onConfirm = { seconds ->
                    showFluidCloudAutoHideDialog = false
                    if (controlsEnabled) {
                        onFluidCloudAutoHideSecondsChange(seconds)
                        if (!settings.isFeatureEnabled(definition.feature)) {
                            onFeatureEnabledChange(definition.feature, true)
                        }
                    }
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.HIDE_STATUS_BAR_CARRIER) {
            val selectedSurfaces =
                HideCarrierSurface.entries
                    .filter { surface ->
                        settings.isHideCarrierSurfaceEnabled(surface)
                    }.toSet()
            SwitchWithDividerPreference(
                checked =
                    settings.isFeatureEnabled(definition.feature) &&
                        selectedSurfaces.isNotEmpty(),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        if (enabled) {
                            showHideCarrierSurfaceDialog = true
                        } else {
                            onFeatureEnabledChange(definition.feature, false)
                        }
                    }
                },
                title = presentation.title,
                summary =
                    I18n.format(
                        Strings.HIDE_CARRIER_SELECTION_SUMMARY,
                        "count" to selectedSurfaces.size.toString(),
                    ),
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showHideCarrierSurfaceDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showHideCarrierSurfaceDialog = false
                }
            }
            HideCarrierSurfaceDialog(
                show = showHideCarrierSurfaceDialog,
                initialHidden = selectedSurfaces,
                onDismissRequest = {
                    showHideCarrierSurfaceDialog = false
                },
                onConfirm = { hidden ->
                    showHideCarrierSurfaceDialog = false
                    if (controlsEnabled) {
                        onHideCarrierSurfacesChange(hidden)
                        if (
                            hidden.isNotEmpty() &&
                                !settings.isFeatureEnabled(definition.feature)
                        ) {
                            onFeatureEnabledChange(definition.feature, true)
                        }
                    }
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.HIDE_DESKTOP_TEXT) {
            val selectedTargets =
                HideDesktopTextTarget.entries
                    .filter { target ->
                        settings.isHideDesktopTextTargetEnabled(target)
                    }.toSet()
            SwitchWithDividerPreference(
                checked =
                    settings.isFeatureEnabled(definition.feature) &&
                        selectedTargets.isNotEmpty(),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        if (enabled) {
                            showHideDesktopTextDialog = true
                        } else {
                            onFeatureEnabledChange(definition.feature, false)
                        }
                    }
                },
                title = presentation.title,
                summary =
                    I18n.format(
                        Strings.HIDE_DESKTOP_TEXT_SELECTION_SUMMARY,
                        "count" to selectedTargets.size.toString(),
                    ),
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showHideDesktopTextDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showHideDesktopTextDialog = false
                }
            }
            HideDesktopTextDialog(
                show = showHideDesktopTextDialog,
                initialHidden = selectedTargets,
                onDismissRequest = {
                    showHideDesktopTextDialog = false
                },
                onConfirm = { hidden ->
                    showHideDesktopTextDialog = false
                    if (controlsEnabled) {
                        onHideDesktopTextTargetsChange(hidden)
                        if (
                            hidden.isNotEmpty() &&
                                !settings.isFeatureEnabled(definition.feature)
                        ) {
                            onFeatureEnabledChange(definition.feature, true)
                        }
                    }
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.HIDE_SELECTED_NOTIFICATIONS) {
            val selectedTargets =
                HideNotificationTarget.entries
                    .filter { target ->
                        settings.isHideNotificationTargetEnabled(target)
                    }.toSet()
            SwitchWithDividerPreference(
                checked =
                    settings.isFeatureEnabled(definition.feature) &&
                        selectedTargets.isNotEmpty(),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        if (enabled) {
                            showHideNotificationDialog = true
                        } else {
                            onFeatureEnabledChange(definition.feature, false)
                        }
                    }
                },
                title = presentation.title,
                summary =
                    I18n.format(
                        Strings.HIDE_SELECTED_NOTIFICATIONS_SELECTION_SUMMARY,
                        "count" to selectedTargets.size.toString(),
                    ),
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showHideNotificationDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showHideNotificationDialog = false
                }
            }
            HideNotificationDialog(
                show = showHideNotificationDialog,
                initialTargets = selectedTargets,
                onDismissRequest = {
                    showHideNotificationDialog = false
                },
                onConfirm = { targets ->
                    showHideNotificationDialog = false
                    if (controlsEnabled) {
                        onHideNotificationTargetsChange(targets)
                        if (
                            targets.isNotEmpty() &&
                                !settings.isFeatureEnabled(definition.feature)
                        ) {
                            onFeatureEnabledChange(definition.feature, true)
                        }
                    }
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.REMOVE_COUNTDOWN) {
            val selectedTargets =
                RemoveCountdownTarget.entries
                    .filter { target ->
                        settings.isRemoveCountdownTargetEnabled(target)
                    }.toSet()
            SwitchWithDividerPreference(
                checked =
                    settings.isFeatureEnabled(definition.feature) &&
                        selectedTargets.isNotEmpty(),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        if (enabled) {
                            showRemoveCountdownDialog = true
                        } else {
                            onFeatureEnabledChange(definition.feature, false)
                        }
                    }
                },
                title = presentation.title,
                summary =
                    I18n.format(
                        Strings.REMOVE_COUNTDOWN_SELECTION_SUMMARY,
                        "count" to selectedTargets.size.toString(),
                    ),
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showRemoveCountdownDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showRemoveCountdownDialog = false
                }
            }
            RemoveCountdownDialog(
                show = showRemoveCountdownDialog,
                initialTargets = selectedTargets,
                onDismissRequest = {
                    showRemoveCountdownDialog = false
                },
                onConfirm = { targets ->
                    showRemoveCountdownDialog = false
                    if (controlsEnabled) {
                        onRemoveCountdownTargetsChange(targets)
                        if (
                            targets.isNotEmpty() &&
                                !settings.isFeatureEnabled(definition.feature)
                        ) {
                            onFeatureEnabledChange(definition.feature, true)
                        }
                    }
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.HIDE_DEVELOPER_MODE) {
            SwitchWithDividerPreference(
                checked = settings.isFeatureEnabled(definition.feature),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        onFeatureEnabledChange(definition.feature, enabled)
                    }
                },
                title = presentation.title,
                summary = presentation.summary,
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showUpstreamReferenceDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showUpstreamReferenceDialog = false
                }
            }
            UpstreamReferenceDialog(
                show = showUpstreamReferenceDialog,
                repository = "dongdevcom/HideDevMode",
                onDismissRequest = {
                    showUpstreamReferenceDialog = false
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.ALLOW_SCREEN_CAPTURE) {
            SwitchWithDividerPreference(
                checked = settings.isFeatureEnabled(definition.feature),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        onFeatureEnabledChange(definition.feature, enabled)
                    }
                },
                title = presentation.title,
                summary = presentation.summary,
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        showUpstreamReferenceDialog = true
                    }
                },
            )
            LaunchedEffect(controlsEnabled) {
                if (!controlsEnabled) {
                    showUpstreamReferenceDialog = false
                }
            }
            OverlayDialog(
                show = showUpstreamReferenceDialog,
                title = I18n.get(Strings.UPSTREAM_REFERENCE_TITLE),
                summary =
                    I18n.format(
                        Strings.UPSTREAM_REFERENCE_SUMMARY,
                        "repository" to "muort521/screenshot",
                    ),
                onDismissRequest = {
                    showUpstreamReferenceDialog = false
                },
            ) {
                DialogButtonBar(
                    negative = null,
                    positive =
                        DialogButtonBarAction(
                            text = I18n.get(Strings.UPSTREAM_REFERENCE_ACTION),
                            recommended = true,
                            onClick = {
                                showUpstreamReferenceDialog = false
                            },
                        ),
                    neutral = null,
                )
            }
            return
        }
        if (definition.hasInlineSwitch) {
            SwitchPreference(
                checked = settings.isFeatureEnabled(definition.feature),
                onCheckedChange = { enabled ->
                    if (controlsEnabled) {
                        onFeatureEnabledChange(definition.feature, enabled)
                    }
                },
                title = presentation.title,
                summary = presentation.summary,
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
            )
            return
        }
        if (destination != null) {
            ArrowPreference(
                title = presentation.title,
                summary = presentation.summary,
                startAction = {
                    OEnhanceIcon(
                        glyph = presentation.glyph,
                        enabled = controlsEnabled,
                    )
                },
                enabled = controlsEnabled,
                onClick = {
                    if (controlsEnabled) {
                        onOpenFeatureDestination(destination)
                    }
                },
            )
            return
        }
        BasicComponent(
            title = presentation.title,
            summary = presentation.summary,
            startAction = {
                OEnhanceIcon(
                    glyph = presentation.glyph,
                    enabled = controlsEnabled,
                )
            },
        )
        return
    }
    BasicComponent(
        title = presentation.title,
        summary = presentation.summary,
        startAction = {
            OEnhanceIcon(presentation.glyph)
        },
        endActions = {
            Text(
                text = definition.availability.label(),
                style = COUITheme.textStyles.bodyM,
                color = COUITheme.colorScheme.labelSecondary,
            )
        },
    )
}

private fun FeatureCategory.title(): String =
    when (this) {
        FeatureCategory.STATUS_BAR_AND_NOTIFICATIONS ->
            I18n.get(Strings.CATEGORY_STATUS_BAR_AND_NOTIFICATIONS)
        FeatureCategory.LAUNCHER_AND_DISPLAY ->
            I18n.get(Strings.CATEGORY_LAUNCHER_AND_DISPLAY)
        FeatureCategory.MULTITASKING -> I18n.get(Strings.CATEGORY_MULTITASKING)
        FeatureCategory.SYSTEM_BEHAVIOR ->
            I18n.get(Strings.CATEGORY_SYSTEM_BEHAVIOR)
        FeatureCategory.INSTALLER_AND_SECURITY ->
            I18n.get(Strings.CATEGORY_INSTALLER_AND_SECURITY)
    }

private fun FeatureAvailability.label(): String =
    when (this) {
        FeatureAvailability.PLANNED -> I18n.get(Strings.UI_PLANNED)
        FeatureAvailability.READY -> I18n.get(Strings.UI_READY)
        FeatureAvailability.DISABLED -> I18n.get(Strings.UI_DISABLED)
    }

private data class FeaturePresentation(
    val title: String,
    val summary: String?,
    val glyph: AppGlyph,
)

private fun EnhancementFeature.presentation(): FeaturePresentation =
    when (this) {
        EnhancementFeature.STATUS_BAR_ICON_SORT ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_STATUS_BAR_ICON_SORT_TITLE),
                summary = null,
                glyph = AppGlyph.STATUS_BAR_ICON_SORT,
            )

        EnhancementFeature.STATUS_BAR_SECONDS ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_STATUS_BAR_SECONDS_TITLE),
                summary = null,
                glyph = AppGlyph.CLOCK_SECONDS,
            )

        EnhancementFeature.SKIP_INSTALLER_SCAN ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_SKIP_INSTALLER_SCAN_TITLE),
                summary = null,
                glyph = AppGlyph.INSTALLER_SCAN_OFF,
            )

        EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION ->
            FeaturePresentation(
                title =
                    I18n.get(
                        Strings.FEATURE_REMOVE_INSTALLER_DOWNGRADE_RESTRICTION_TITLE,
                    ),
                summary = null,
                glyph = AppGlyph.INSTALLER_DOWNGRADE_OFF,
            )

        EnhancementFeature.NETWORK_SPEED_REFRESH_1S ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_NETWORK_SPEED_REFRESH_1S_TITLE),
                summary = null,
                glyph = AppGlyph.NETWORK_SPEED,
            )

        EnhancementFeature.FLUID_CLOUD_AUTO_HIDE ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_FLUID_CLOUD_AUTO_HIDE_TITLE),
                summary = null,
                glyph = AppGlyph.FLUID_CLOUD_AUTO_HIDE,
            )

        EnhancementFeature.HIDE_STATUS_BAR_CARRIER ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_HIDE_STATUS_BAR_CARRIER_TITLE),
                summary = null,
                glyph = AppGlyph.HIDE_STATUS_BAR_CARRIER,
            )

        EnhancementFeature.HIDE_DESKTOP_TEXT ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_HIDE_DESKTOP_TEXT_TITLE),
                summary = null,
                glyph = AppGlyph.HIDE_DESKTOP_TEXT,
            )

        EnhancementFeature.HIDE_DESKTOP_APPS ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_HIDE_DESKTOP_APPS_TITLE),
                summary = null,
                glyph = AppGlyph.HIDE_DESKTOP_APPS,
            )

        EnhancementFeature.HIDE_SELECTED_NOTIFICATIONS ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_HIDE_SELECTED_NOTIFICATIONS_TITLE),
                summary = null,
                glyph = AppGlyph.HIDE_SELECTED_NOTIFICATIONS,
            )

        EnhancementFeature.REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT ->
            FeaturePresentation(
                title =
                    I18n.get(
                        Strings.FEATURE_REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT_TITLE,
                    ),
                summary =
                    I18n.get(
                        Strings.FEATURE_REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT_SUMMARY,
                    ),
                glyph = AppGlyph.REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT,
            )

        EnhancementFeature.HIDE_DEVELOPER_MODE ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_HIDE_DEVELOPER_MODE_TITLE),
                summary = I18n.get(Strings.FEATURE_HIDE_DEVELOPER_MODE_SUMMARY),
                glyph = AppGlyph.HIDE_DEVELOPER_MODE,
            )

        EnhancementFeature.HIDE_BATTERY_CHARGING_ICON ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_HIDE_BATTERY_CHARGING_ICON_TITLE),
                summary = null,
                glyph = AppGlyph.HIDE_BATTERY_CHARGING_ICON,
            )

        EnhancementFeature.FORCE_DARK_ALL_APPS ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_FORCE_DARK_ALL_APPS_TITLE),
                summary = null,
                glyph = AppGlyph.FORCE_DARK,
            )

        EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_REMOVE_HEARING_SAFETY_REMINDER_TITLE),
                summary = null,
                glyph = AppGlyph.HEARING_SAFETY_OFF,
            )

        EnhancementFeature.REMOVE_COUNTDOWN ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_REMOVE_COUNTDOWN_TITLE),
                summary = null,
                glyph = AppGlyph.COUNTDOWN_OFF,
            )

        EnhancementFeature.FILE_PICKER_DEFAULT_FILES ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_FILE_PICKER_DEFAULT_FILES_TITLE),
                summary = null,
                glyph = AppGlyph.FILE_PICKER_DEFAULT_FILES,
            )

        EnhancementFeature.REMOVE_VPN_NETWORK_WARNING ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_REMOVE_VPN_NETWORK_WARNING_TITLE),
                summary = null,
                glyph = AppGlyph.VPN_WARNING_OFF,
            )

        EnhancementFeature.VPN_TETHERING ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_VPN_TETHERING_TITLE),
                summary = I18n.get(Strings.FEATURE_VPN_TETHERING_SUMMARY),
                glyph = AppGlyph.VPN_TETHERING,
            )

        EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY ->
            FeaturePresentation(
                title =
                    I18n.get(
                        Strings.FEATURE_DISABLE_THREE_FINGER_AI_MEMORY_TITLE,
                    ),
                summary = null,
                glyph = AppGlyph.THREE_FINGER_MEMORY,
            )

        EnhancementFeature.REMOVE_APP_CLONE_LIMIT ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_REMOVE_APP_CLONE_LIMIT_TITLE),
                summary = I18n.get(Strings.FEATURE_REMOVE_APP_CLONE_LIMIT_SUMMARY),
                glyph = AppGlyph.APP_CLONE_LIMIT,
            )

        EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_ALLOW_ALL_APPS_FLOATING_WINDOW_TITLE),
                summary = null,
                glyph = AppGlyph.FLOATING_WINDOW,
            )

        EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_ALLOW_ALL_APPS_SPLIT_SCREEN_TITLE),
                summary = null,
                glyph = AppGlyph.ALL_APPS_SPLIT_SCREEN,
            )

        EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_REMOVE_RECENT_SPLIT_SCREEN_TITLE),
                summary = null,
                glyph = AppGlyph.RECENT_SPLIT_SCREEN_OFF,
            )

        EnhancementFeature.SHOW_RECENT_MEMORY_INFO ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_SHOW_RECENT_MEMORY_INFO_TITLE),
                summary = null,
                glyph = AppGlyph.RECENT_MEMORY_INFO,
            )

        EnhancementFeature.RECENT_APP_ICON_DETAILS ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_RECENT_APP_ICON_DETAILS_TITLE),
                summary = null,
                glyph = AppGlyph.RECENT_APP_ICON_DETAILS,
            )

        EnhancementFeature.CORE_PATCH ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_CORE_PATCH_TITLE),
                summary = null,
                glyph = AppGlyph.CORE_PATCH,
            )

        EnhancementFeature.ALLOW_SCREEN_CAPTURE ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_ALLOW_SCREEN_CAPTURE_TITLE),
                summary = null,
                glyph = AppGlyph.SCREEN_CAPTURE,
            )

        EnhancementFeature.XIAOBU_MATERIAL,
        EnhancementFeature.XIAOBU_FONT_WEIGHT ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_XIAOBU_MATERIAL_TITLE),
                summary = null,
                glyph = AppGlyph.XIAOBU_MATERIAL,
            )

        EnhancementFeature.DARK_SPLASH ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_DARK_SPLASH_TITLE),
                summary = null,
                glyph = AppGlyph.DARK_SPLASH,
            )

        EnhancementFeature.DISABLE_APP_BRIGHTNESS ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_DISABLE_APP_BRIGHTNESS_TITLE),
                summary = null,
                glyph = AppGlyph.THEME_MODE,
            )

        EnhancementFeature.ICON_STYLE ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_ICON_TITLE),
                summary = I18n.get(Strings.FEATURE_ICON_SUMMARY),
                glyph = AppGlyph.ICON_STYLE,
            )
    }
