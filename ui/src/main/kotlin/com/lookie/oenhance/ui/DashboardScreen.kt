package com.lookie.oenhance.ui

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.lookie.oenhance.contract.DashboardSnapshot
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.FeatureAvailability
import com.lookie.oenhance.contract.FeatureCategory
import com.lookie.oenhance.contract.FeatureDefinition
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.designsystem.AppGlyph
import com.lookie.oenhance.designsystem.OEnhanceIcon
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.DropdownEntry
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TopAppBar
import io.github.suqi8.coui.kmp.basic.TopAppBarSearchBar
import io.github.suqi8.coui.kmp.basic.rememberTopAppBarSearchState
import io.github.suqi8.coui.kmp.basic.topAppBarSearchContent
import io.github.suqi8.coui.kmp.basic.topAppBarSearchResults
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.basic.More
import io.github.suqi8.coui.kmp.menu.OverlayIconDropdownMenu
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.COUILayoutGrid
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic

@Composable
fun DashboardScreen(
    state: DashboardSnapshot,
    onFeatureEnabledChange: (EnhancementFeature, Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onReset: () -> Unit,
    onExportLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    val searchState = rememberTopAppBarSearchState(active = searching)
    val hasPendingChanges = state.settings != EnhancementSettings()
    val featureSections =
        remember(state.features) {
            state.features
                .filter { definition -> definition.category != FeatureCategory.APPEARANCE }
                .groupBy(FeatureDefinition::category)
                .toList()
        }
    val matchingSections =
        remember(featureSections, query) {
            val needle = query.trim()
            if (needle.isEmpty()) {
                featureSections
            } else {
                featureSections
                    .map { (category, definitions) ->
                        category to
                            definitions.filter { definition ->
                                definition.feature.matches(needle)
                            }
                    }
                    .filter { (_, definitions) -> definitions.isNotEmpty() }
            }
        }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = I18n.get(Strings.APP_NAME),
                largeTitle = I18n.get(Strings.APP_NAME),
                actions = {
                    OverlayIconDropdownMenu(
                        entry =
                            DropdownEntry(
                                items =
                                    listOf(
                                        DropdownItem(
                                            text = I18n.get(Strings.UI_RESET),
                                            enabled = hasPendingChanges,
                                            onClick = onReset,
                                        ),
                                        DropdownItem(
                                            text = I18n.get(Strings.UI_EXPORT_LOGS),
                                            onClick = onExportLogs,
                                        ),
                                    ),
                            ),
                        enabled = true,
                    ) {
                        Icon(
                            imageVector = COUIIcons.Basic.More,
                            contentDescription = I18n.get(Strings.UI_MORE_OPTIONS),
                        )
                    }
                },
                searchState = searchState,
                bottomContent = {
                    TopAppBarSearchBar(
                        query = query,
                        onQueryChange = { query = it },
                        expanded = searching,
                        onExpandedChange = { active ->
                            searching = active
                            if (!active) query = ""
                        },
                        cancelText = I18n.get(Strings.UI_SEARCH_CANCEL),
                        label = I18n.get(Strings.UI_SEARCH_HINT),
                    )
                },
            )
        },
    ) { paddingValues ->
        CompositionLocalProvider(LocalOverscrollFactory provides null) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (searchState.isContentVisible) {
                    DashboardContent(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .topAppBarSearchContent(searchState)
                                .scrollEndHaptic()
                                .overScrollVertical()
                                .verticalScroll(
                                    state = scrollState,
                                    flingBehavior = rememberCOUIFlingBehavior(),
                                ),
                        state = state,
                        sections = featureSections,
                        onFeatureEnabledChange = onFeatureEnabledChange,
                        onOpenSettings = onOpenSettings,
                        contentPadding = paddingValues,
                    )
                }
                if (searchState.isResultsVisible && query.isNotBlank()) {
                    DashboardContent(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .topAppBarSearchResults(searchState)
                                .scrollEndHaptic()
                                .overScrollVertical()
                                .verticalScroll(
                                    rememberScrollState(),
                                    flingBehavior = rememberCOUIFlingBehavior(),
                                ),
                        state = state,
                        sections = matchingSections,
                        onFeatureEnabledChange = onFeatureEnabledChange,
                        onOpenSettings = onOpenSettings,
                        contentPadding = paddingValues,
                        showSearchResultsHeading = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardContent(
    state: DashboardSnapshot,
    sections: List<Pair<FeatureCategory, List<FeatureDefinition>>>,
    onFeatureEnabledChange: (EnhancementFeature, Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    showSearchResultsHeading: Boolean = false,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(contentPadding)
                .padding(
                    top = COUILayoutGrid.GutterExpanded,
                    bottom = COUILayoutGrid.MarginLarge,
                ),
    ) {
        if (showSearchResultsHeading) {
            PreferenceCategory(title = I18n.get(Strings.UI_SEARCH_RESULTS))
        }

        sections.forEach { (category, features) ->
            PreferenceCategory(title = category.title())
            SectionCard {
                features.forEach { definition ->
                    item(key = definition.feature) {
                        FeatureRow(
                            definition = definition,
                            settings = state.settings,
                            onFeatureEnabledChange = onFeatureEnabledChange,
                        )
                    }
                }
            }
        }

        if (showSearchResultsHeading && sections.isEmpty()) {
            SectionCard {
                item(key = "search_empty") {
                    BasicComponent(title = I18n.get(Strings.UI_SEARCH_EMPTY))
                }
            }
        }

        if (!showSearchResultsHeading) {
            PreferenceCategory(title = I18n.get(Strings.UI_GENERAL))
            SectionCard {
                item(key = "settings") {
                    ArrowPreference(
                        title = I18n.get(Strings.UI_SETTINGS),
                        summary = I18n.get(Strings.UI_SETTINGS_SUMMARY),
                        startAction = {
                            OEnhanceIcon(AppGlyph.APPEARANCE)
                        },
                        onClick = onOpenSettings,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(COUILayoutGrid.GutterExpanded))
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

@Composable
private fun FeatureRow(
    definition: FeatureDefinition,
    settings: EnhancementSettings,
    onFeatureEnabledChange: (EnhancementFeature, Boolean) -> Unit,
) {
    val presentation = definition.feature.presentation()
    if (definition.availability == FeatureAvailability.READY) {
        SwitchPreference(
            checked = settings.isFeatureEnabled(definition.feature),
            onCheckedChange = { enabled ->
                onFeatureEnabledChange(definition.feature, enabled)
            },
            title = presentation.title,
            summary = presentation.summary,
            startAction = {
                OEnhanceIcon(presentation.glyph)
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
        FeatureCategory.SYSTEM -> I18n.get(Strings.CATEGORY_SYSTEM)
        FeatureCategory.APPEARANCE -> I18n.get(Strings.CATEGORY_APPEARANCE)
    }

private fun FeatureAvailability.label(): String =
    when (this) {
        FeatureAvailability.PLANNED -> I18n.get(Strings.UI_PLANNED)
        FeatureAvailability.READY -> I18n.get(Strings.UI_READY)
        FeatureAvailability.DISABLED -> I18n.get(Strings.UI_DISABLED)
    }

private data class FeaturePresentation(
    val title: String,
    val summary: String,
    val glyph: AppGlyph,
)

private fun EnhancementFeature.presentation(): FeaturePresentation =
    when (this) {
        EnhancementFeature.STATUS_BAR_SECONDS ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_STATUS_BAR_SECONDS_TITLE),
                summary = I18n.get(Strings.FEATURE_STATUS_BAR_SECONDS_SUMMARY),
                glyph = AppGlyph.CLOCK_SECONDS,
            )

        EnhancementFeature.SKIP_INSTALLER_SCAN ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_SKIP_INSTALLER_SCAN_TITLE),
                summary = I18n.get(Strings.FEATURE_SKIP_INSTALLER_SCAN_SUMMARY),
                glyph = AppGlyph.INSTALLER_SCAN_OFF,
            )

        EnhancementFeature.NETWORK_SPEED_REFRESH_1S ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_NETWORK_SPEED_REFRESH_1S_TITLE),
                summary = I18n.get(Strings.FEATURE_NETWORK_SPEED_REFRESH_1S_SUMMARY),
                glyph = AppGlyph.NETWORK_SPEED,
            )

        EnhancementFeature.REMOVE_VPN_NETWORK_WARNING ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_REMOVE_VPN_NETWORK_WARNING_TITLE),
                summary = I18n.get(Strings.FEATURE_REMOVE_VPN_NETWORK_WARNING_SUMMARY),
                glyph = AppGlyph.VPN_WARNING_OFF,
            )

        EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY ->
            FeaturePresentation(
                title =
                    I18n.get(
                        Strings.FEATURE_DISABLE_THREE_FINGER_AI_MEMORY_TITLE,
                    ),
                summary =
                    I18n.get(
                        Strings.FEATURE_DISABLE_THREE_FINGER_AI_MEMORY_SUMMARY,
                    ),
                glyph = AppGlyph.THREE_FINGER_MEMORY,
            )

        EnhancementFeature.DARK_SPLASH ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_DARK_SPLASH_TITLE),
                summary = I18n.get(Strings.FEATURE_DARK_SPLASH_SUMMARY),
                glyph = AppGlyph.DARK_SPLASH,
            )

        EnhancementFeature.ICON_STYLE ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_ICON_TITLE),
                summary = I18n.get(Strings.FEATURE_ICON_SUMMARY),
                glyph = AppGlyph.ICON_STYLE,
            )
    }

private fun EnhancementFeature.matches(query: String): Boolean {
    val presentation = presentation()
    return listOf(presentation.title, presentation.summary, name)
        .any { it.contains(query, ignoreCase = true) }
}
