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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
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
import io.github.suqi8.coui.kmp.basic.CancelButton
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.DropdownEntry
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.EmptyState
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.InputField
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.SearchBar
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TopAppBar
import io.github.suqi8.coui.kmp.basic.TopTips
import io.github.suqi8.coui.kmp.basic.ToolbarFloatingSearchBar
import io.github.suqi8.coui.kmp.basic.ToolbarSearchAnchor
import io.github.suqi8.coui.kmp.basic.rememberToolbarSearchState
import io.github.suqi8.coui.kmp.basic.toolbarSearchEntry
import io.github.suqi8.coui.kmp.basic.toolbarSearchItem
import io.github.suqi8.coui.kmp.blur.TopAppBarGlow
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.LocalPanelMaterialBlur
import io.github.suqi8.coui.kmp.effect.LocalPopupMaterialBlur
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.basic.More
import io.github.suqi8.coui.kmp.icon.basic.Search
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.menu.OverlayIconDropdownMenu
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.LocalContentColor
import io.github.suqi8.coui.kmp.utils.COUILayoutGrid
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic

@Composable
fun DashboardScreen(
    state: DashboardSnapshot,
    moduleActive: Boolean?,
    onFeatureEnabledChange: (EnhancementFeature, Boolean) -> Unit,
    onOpenCorePatch: () -> Unit,
    onOpenXiaobuMaterial: () -> Unit,
    onReset: () -> Unit,
    onHotReloadModule: () -> Unit,
    onExportLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val colors = COUITheme.colorScheme
    val backdrop = rememberPageBackdrop()
    val materialBackdrop = rememberMaterialBackdropProvider(backdrop)
    val popupBlur = rememberPopupMaterialBlur(backdrop)
    val scrollBehavior = COUIScrollBehavior()
    var query by rememberSaveable { mutableStateOf("") }
    var showResetConfirmation by rememberSaveable { mutableStateOf(false) }
    var showHotReloadConfirmation by rememberSaveable { mutableStateOf(false) }
    val searchState = rememberToolbarSearchState()
    val controlsEnabled = moduleActive == true
    val onSearchExpandedChange: (Boolean) -> Unit = { expanded ->
        if (controlsEnabled) {
            if (expanded) {
                searchState.expand()
            } else {
                query = ""
                searchState.collapse()
            }
        }
    }
    LaunchedEffect(controlsEnabled) {
        if (!controlsEnabled) {
            query = ""
            if (searchState.expanded) {
                searchState.collapse()
            }
            showResetConfirmation = false
            showHotReloadConfirmation = false
        }
    }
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
        contentWindowInsets =
            WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
            ),
        topBar = {
            CompositionLocalProvider(
                LocalMaterialBackdrop provides materialBackdrop,
                LocalPopupMaterialBlur provides popupBlur,
            ) {
                val fadedTitleColor =
                    colors.labelPrimary.copy(
                        alpha = colors.labelPrimary.alpha * searchState.toolbarTitleAlpha,
                    )
                Box {
                    ToolbarSearchAnchor(state = searchState) {
                        TopAppBar(
                            title = I18n.get(Strings.APP_NAME),
                            color =
                                if (backdrop != null) {
                                    Color.Transparent
                                } else {
                                    colors.backgroundWithCard
                                },
                            titleColor = fadedTitleColor,
                            largeTitle = I18n.get(Strings.APP_NAME),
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
                                if (controlsEnabled) {
                                    OverlayIconDropdownMenu(
                                        entry =
                                            DropdownEntry(
                                                items =
                                                    listOf(
                                                        DropdownItem(
                                                            text = I18n.get(Strings.UI_RESET),
                                                            enabled = hasPendingChanges,
                                                            onClick = { showResetConfirmation = true },
                                                        ),
                                                        DropdownItem(
                                                            text = I18n.get(Strings.UI_HOT_RELOAD_MODULE),
                                                            onClick = { showHotReloadConfirmation = true },
                                                        ),
                                                        DropdownItem(
                                                            text = I18n.get(Strings.UI_EXPORT_LOGS),
                                                            onClick = onExportLogs,
                                                        ),
                                                    ),
                                            ),
                                        modifier = Modifier.toolbarSearchItem(searchState),
                                        enabled = true,
                                    ) {
                                        Icon(
                                            imageVector = COUIIcons.Basic.More,
                                            contentDescription = I18n.get(Strings.UI_MORE_OPTIONS),
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = {},
                                        modifier = Modifier.toolbarSearchItem(searchState),
                                        enabled = false,
                                        material = false,
                                    ) {
                                        Icon(
                                            imageVector = COUIIcons.Basic.More,
                                            contentDescription = I18n.get(Strings.UI_MORE_OPTIONS),
                                            tint = colors.disabledNeutral,
                                        )
                                    }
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
                                        onQueryChange = { query = it },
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
            }
        },
    ) { paddingValues ->
        CompositionLocalProvider(LocalOverscrollFactory provides null) {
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
                CompositionLocalProvider(
                    LocalPopupMaterialBlur provides popupBlur,
                    LocalPanelMaterialBlur provides popupBlur,
                ) {
                    ConfirmationDialog(
                        show = showResetConfirmation,
                        title = I18n.get(Strings.UI_RESET_CONFIRM_TITLE),
                        summary = I18n.get(Strings.UI_RESET_CONFIRM_SUMMARY),
                        confirmText = I18n.get(Strings.UI_RESET),
                        destructive = true,
                        onDismissRequest = { showResetConfirmation = false },
                        onConfirm = {
                            showResetConfirmation = false
                            onReset()
                        },
                    )
                    ConfirmationDialog(
                        show = showHotReloadConfirmation,
                        title = I18n.get(Strings.UI_HOT_RELOAD_CONFIRM_TITLE),
                        summary = I18n.get(Strings.UI_HOT_RELOAD_CONFIRM_SUMMARY),
                        confirmText = I18n.get(Strings.UI_HOT_RELOAD_CONFIRM_ACTION),
                        destructive = false,
                        onDismissRequest = { showHotReloadConfirmation = false },
                        onConfirm = {
                            showHotReloadConfirmation = false
                            onHotReloadModule()
                        },
                    )
                    if (!searchState.expanded || query.isBlank()) {
                        DashboardContent(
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
                            state = state,
                            sections = featureSections,
                            moduleActive = moduleActive,
                            onFeatureEnabledChange = onFeatureEnabledChange,
                            onOpenCorePatch = onOpenCorePatch,
                            onOpenXiaobuMaterial = onOpenXiaobuMaterial,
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
                                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                                        .verticalScroll(
                                            rememberScrollState(),
                                            flingBehavior = rememberCOUIFlingBehavior(),
                                        ),
                                state = state,
                                sections = matchingSections,
                                moduleActive = moduleActive,
                                onFeatureEnabledChange = onFeatureEnabledChange,
                                onOpenCorePatch = onOpenCorePatch,
                                onOpenXiaobuMaterial = onOpenXiaobuMaterial,
                                contentPadding = paddingValues,
                                showSearchResultsHeading = true,
                            )
                        }
                    }
                }
            }
        }
    }

}

@Composable
private fun ConfirmationDialog(
    show: Boolean,
    title: String,
    summary: String,
    confirmText: String,
    destructive: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = title,
        summary = summary,
        onDismissRequest = onDismissRequest,
    ) {
        DialogButtonBar(
            negative =
                DialogButtonBarAction(
                    text = I18n.get(Strings.UI_CANCEL),
                    onClick = onDismissRequest,
                ),
            positive =
                if (destructive) {
                    null
                } else {
                    DialogButtonBarAction(
                        text = confirmText,
                        recommended = true,
                        onClick = onConfirm,
                    )
                },
            neutral =
                if (destructive) {
                    DialogButtonBarAction(
                        text = confirmText,
                        onClick = onConfirm,
                    )
                } else {
                    null
                },
        )
    }
}

@Composable
private fun DashboardContent(
    state: DashboardSnapshot,
    sections: List<Pair<FeatureCategory, List<FeatureDefinition>>>,
    moduleActive: Boolean?,
    onFeatureEnabledChange: (EnhancementFeature, Boolean) -> Unit,
    onOpenCorePatch: () -> Unit,
    onOpenXiaobuMaterial: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    showSearchResultsHeading: Boolean = false,
) {
    val controlsEnabled = moduleActive == true
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(contentPadding)
                .padding(
                    top = COUILayoutGrid.GutterExpanded,
                    bottom = COUILayoutGrid.MarginLarge,
                )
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
                            controlsEnabled = controlsEnabled,
                            onFeatureEnabledChange = onFeatureEnabledChange,
                            onOpenCorePatch = onOpenCorePatch,
                            onOpenXiaobuMaterial = onOpenXiaobuMaterial,
                        )
                    }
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
    controlsEnabled: Boolean,
    onFeatureEnabledChange: (EnhancementFeature, Boolean) -> Unit,
    onOpenCorePatch: () -> Unit,
    onOpenXiaobuMaterial: () -> Unit,
) {
    val presentation = definition.feature.presentation()
    if (definition.availability == FeatureAvailability.READY) {
        if (definition.feature == EnhancementFeature.CORE_PATCH) {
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
                        onOpenCorePatch()
                    }
                },
            )
            return
        }
        if (definition.feature == EnhancementFeature.XIAOBU_MATERIAL) {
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
                        onOpenXiaobuMaterial()
                    }
                },
            )
            return
        }
        SwitchPreference(
            checked = settings.isFeatureEnabled(definition.feature),
            onCheckedChange = { enabled ->
                onFeatureEnabledChange(definition.feature, enabled)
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
        FeatureCategory.STATUS_BAR -> I18n.get(Strings.CATEGORY_STATUS_BAR)
        FeatureCategory.INSTALLER -> I18n.get(Strings.CATEGORY_INSTALLER)
        FeatureCategory.MULTITASKING -> I18n.get(Strings.CATEGORY_MULTITASKING)
        FeatureCategory.REMINDERS -> I18n.get(Strings.CATEGORY_REMINDERS)
        FeatureCategory.GESTURES -> I18n.get(Strings.CATEGORY_GESTURES)
        FeatureCategory.CAPTURE -> I18n.get(Strings.CATEGORY_CAPTURE)
        FeatureCategory.INPUT_METHOD -> I18n.get(Strings.CATEGORY_INPUT_METHOD)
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

        EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION ->
            FeaturePresentation(
                title =
                    I18n.get(
                        Strings.FEATURE_REMOVE_INSTALLER_DOWNGRADE_RESTRICTION_TITLE,
                    ),
                summary =
                    I18n.get(
                        Strings.FEATURE_REMOVE_INSTALLER_DOWNGRADE_RESTRICTION_SUMMARY,
                    ),
                glyph = AppGlyph.INSTALLER_DOWNGRADE_OFF,
            )

        EnhancementFeature.NETWORK_SPEED_REFRESH_1S ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_NETWORK_SPEED_REFRESH_1S_TITLE),
                summary = I18n.get(Strings.FEATURE_NETWORK_SPEED_REFRESH_1S_SUMMARY),
                glyph = AppGlyph.NETWORK_SPEED,
            )

        EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_REMOVE_HEARING_SAFETY_REMINDER_TITLE),
                summary = I18n.get(Strings.FEATURE_REMOVE_HEARING_SAFETY_REMINDER_SUMMARY),
                glyph = AppGlyph.HEARING_SAFETY_OFF,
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

        EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_ALLOW_ALL_APPS_FLOATING_WINDOW_TITLE),
                summary = I18n.get(Strings.FEATURE_ALLOW_ALL_APPS_FLOATING_WINDOW_SUMMARY),
                glyph = AppGlyph.FLOATING_WINDOW,
            )

        EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_ALLOW_ALL_APPS_SPLIT_SCREEN_TITLE),
                summary = I18n.get(Strings.FEATURE_ALLOW_ALL_APPS_SPLIT_SCREEN_SUMMARY),
                glyph = AppGlyph.ALL_APPS_SPLIT_SCREEN,
            )

        EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_REMOVE_RECENT_SPLIT_SCREEN_TITLE),
                summary = I18n.get(Strings.FEATURE_REMOVE_RECENT_SPLIT_SCREEN_SUMMARY),
                glyph = AppGlyph.RECENT_SPLIT_SCREEN_OFF,
            )

        EnhancementFeature.SHOW_RECENT_MEMORY_INFO ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_SHOW_RECENT_MEMORY_INFO_TITLE),
                summary = I18n.get(Strings.FEATURE_SHOW_RECENT_MEMORY_INFO_SUMMARY),
                glyph = AppGlyph.RECENT_MEMORY_INFO,
            )

        EnhancementFeature.CORE_PATCH ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_CORE_PATCH_TITLE),
                summary = I18n.get(Strings.FEATURE_CORE_PATCH_SUMMARY),
                glyph = AppGlyph.CORE_PATCH,
            )

        EnhancementFeature.ALLOW_SCREEN_CAPTURE ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_ALLOW_SCREEN_CAPTURE_TITLE),
                summary = I18n.get(Strings.FEATURE_ALLOW_SCREEN_CAPTURE_SUMMARY),
                glyph = AppGlyph.SCREEN_CAPTURE,
            )

        EnhancementFeature.XIAOBU_MATERIAL ->
            FeaturePresentation(
                title = I18n.get(Strings.FEATURE_XIAOBU_MATERIAL_TITLE),
                summary = I18n.get(Strings.FEATURE_XIAOBU_MATERIAL_SUMMARY),
                glyph = AppGlyph.XIAOBU_MATERIAL,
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
