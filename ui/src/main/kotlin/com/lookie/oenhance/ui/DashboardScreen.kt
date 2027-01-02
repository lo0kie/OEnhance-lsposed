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
import com.lookie.oenhance.contract.DataActivityIndicatorTarget
import com.lookie.oenhance.contract.EnhancementFeature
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
import io.github.suqi8.coui.kmp.icon.basic.Search
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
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
    onHideDataActivityIndicatorTargetsChange: (Set<DataActivityIndicatorTarget>) -> Unit,
    onHideDesktopTextTargetsChange: (Set<HideDesktopTextTarget>) -> Unit,
    onHideNotificationTargetsChange: (Set<HideNotificationTarget>) -> Unit,
    onRemoveCountdownTargetsChange: (Set<RemoveCountdownTarget>) -> Unit,
    onNetworkSpeedIntervalChange: (Int) -> Unit,
    onFluidCloudAutoHideSecondsChange: (Int) -> Unit,
    onNotificationCenterDateFormatChange: (String) -> Unit,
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
                onHideDataActivityIndicatorTargetsChange =
                    onHideDataActivityIndicatorTargetsChange,
                onHideDesktopTextTargetsChange = onHideDesktopTextTargetsChange,
                onHideNotificationTargetsChange = onHideNotificationTargetsChange,
                onRemoveCountdownTargetsChange = onRemoveCountdownTargetsChange,
                onNetworkSpeedIntervalChange = onNetworkSpeedIntervalChange,
                onFluidCloudAutoHideSecondsChange = onFluidCloudAutoHideSecondsChange,
                onNotificationCenterDateFormatChange =
                    onNotificationCenterDateFormatChange,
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
                    onHideDataActivityIndicatorTargetsChange =
                        onHideDataActivityIndicatorTargetsChange,
                    onHideDesktopTextTargetsChange = onHideDesktopTextTargetsChange,
                    onHideNotificationTargetsChange = onHideNotificationTargetsChange,
                    onRemoveCountdownTargetsChange = onRemoveCountdownTargetsChange,
                    onNetworkSpeedIntervalChange = onNetworkSpeedIntervalChange,
                    onFluidCloudAutoHideSecondsChange = onFluidCloudAutoHideSecondsChange,
                    onNotificationCenterDateFormatChange =
                        onNotificationCenterDateFormatChange,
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
    onHideDataActivityIndicatorTargetsChange: (Set<DataActivityIndicatorTarget>) -> Unit,
    onHideDesktopTextTargetsChange: (Set<HideDesktopTextTarget>) -> Unit,
    onHideNotificationTargetsChange: (Set<HideNotificationTarget>) -> Unit,
    onRemoveCountdownTargetsChange: (Set<RemoveCountdownTarget>) -> Unit,
    onNetworkSpeedIntervalChange: (Int) -> Unit,
    onFluidCloudAutoHideSecondsChange: (Int) -> Unit,
    onNotificationCenterDateFormatChange: (String) -> Unit,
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
                            onHideDataActivityIndicatorTargetsChange =
                                onHideDataActivityIndicatorTargetsChange,
                            onHideDesktopTextTargetsChange =
                                onHideDesktopTextTargetsChange,
                            onHideNotificationTargetsChange =
                                onHideNotificationTargetsChange,
                            onRemoveCountdownTargetsChange =
                                onRemoveCountdownTargetsChange,
                            onFluidCloudAutoHideSecondsChange = onFluidCloudAutoHideSecondsChange,
                            onNotificationCenterDateFormatChange =
                                onNotificationCenterDateFormatChange,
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
