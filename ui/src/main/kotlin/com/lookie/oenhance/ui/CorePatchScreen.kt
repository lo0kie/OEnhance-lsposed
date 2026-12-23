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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.DashboardSnapshot
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.designsystem.AppGlyph
import com.lookie.oenhance.designsystem.imageVector
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.TopAppBar
import io.github.suqi8.coui.kmp.basic.TopTips
import io.github.suqi8.coui.kmp.blur.TopAppBarGlow
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.COUILayoutGrid
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic

@Composable
fun CorePatchScreen(
    state: DashboardSnapshot,
    moduleActive: Boolean?,
    onOptionChange: (CorePatchOption, Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val colors = COUITheme.colorScheme
    val backdrop = rememberPageBackdrop()
    val materialBackdrop = rememberMaterialBackdropProvider(backdrop)
    val scrollBehavior = COUIScrollBehavior()
    val controlsEnabled = moduleActive == true
    val title = I18n.get(Strings.FEATURE_CORE_PATCH_TITLE)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            CompositionLocalProvider(LocalMaterialBackdrop provides materialBackdrop) {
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
                    CorePatchSection.entries.forEach { section ->
                        PreferenceCategory(title = section.title())
                        SectionCard {
                            section.options.forEach { option ->
                                item(key = option) {
                                    SwitchPreference(
                                        checked =
                                            state.settings.isCorePatchEnabled(option),
                                        onCheckedChange = { enabled ->
                                            if (controlsEnabled) {
                                                onOptionChange(option, enabled)
                                            }
                                        },
                                        title = option.title(),
                                        summary = option.summary(),
                                        enabled =
                                            controlsEnabled &&
                                                option.requiredOptions.all { required ->
                                                    state.settings.isCorePatchEnabled(required)
                                                },
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(COUILayoutGrid.GutterExpanded))
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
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

private enum class CorePatchSection(
    val options: List<CorePatchOption>,
) {
    INSTALL_LIMITS(
        listOf(
            CorePatchOption.ALLOW_DOWNGRADE,
            CorePatchOption.BYPASS_MIN_SDK,
            CorePatchOption.BYPASS_RESOURCE_ARSC_RESTRICTIONS,
        ),
    ),
    SIGNATURE_VERIFICATION(
        listOf(
            CorePatchOption.BYPASS_SIGNATURE_VERIFICATION,
            CorePatchOption.ALLOW_SIGNATURE_MISMATCH,
            CorePatchOption.BYPASS_EXACT_SIGNATURE_MATCH,
            CorePatchOption.USE_PREVIOUS_SIGNATURES,
            CorePatchOption.BYPASS_SHARED_USER,
            CorePatchOption.DISABLE_VERIFICATION_AGENT,
            CorePatchOption.DISABLE_DEVELOPER_VERIFICATION,
        ),
    ),
    ADVANCED(
        listOf(
            CorePatchOption.ALLOW_SYSTEM_APP_HIDDEN_APIS,
        ),
    ),
    ;
}

private fun CorePatchSection.title(): String =
    when (this) {
        CorePatchSection.INSTALL_LIMITS ->
            I18n.get(Strings.CORE_PATCH_CATEGORY_INSTALL_LIMITS)
        CorePatchSection.SIGNATURE_VERIFICATION ->
            I18n.get(Strings.CORE_PATCH_CATEGORY_SIGNATURE_VERIFICATION)
        CorePatchSection.ADVANCED ->
            I18n.get(Strings.CORE_PATCH_CATEGORY_ADVANCED)
    }

private fun CorePatchOption.title(): String =
    when (this) {
        CorePatchOption.ALLOW_DOWNGRADE ->
            I18n.get(Strings.CORE_PATCH_ALLOW_DOWNGRADE_TITLE)
        CorePatchOption.BYPASS_MIN_SDK ->
            I18n.get(Strings.CORE_PATCH_BYPASS_MIN_SDK_TITLE)
        CorePatchOption.BYPASS_SIGNATURE_VERIFICATION ->
            I18n.get(Strings.CORE_PATCH_BYPASS_SIGNATURE_VERIFICATION_TITLE)
        CorePatchOption.BYPASS_RESOURCE_ARSC_RESTRICTIONS ->
            I18n.get(Strings.CORE_PATCH_BYPASS_RESOURCE_ARSC_RESTRICTIONS_TITLE)
        CorePatchOption.ALLOW_SIGNATURE_MISMATCH ->
            I18n.get(Strings.CORE_PATCH_ALLOW_SIGNATURE_MISMATCH_TITLE)
        CorePatchOption.BYPASS_EXACT_SIGNATURE_MATCH ->
            I18n.get(Strings.CORE_PATCH_BYPASS_EXACT_SIGNATURE_MATCH_TITLE)
        CorePatchOption.USE_PREVIOUS_SIGNATURES ->
            I18n.get(Strings.CORE_PATCH_USE_PREVIOUS_SIGNATURES_TITLE)
        CorePatchOption.BYPASS_SHARED_USER ->
            I18n.get(Strings.CORE_PATCH_BYPASS_SHARED_USER_TITLE)
        CorePatchOption.ALLOW_SYSTEM_APP_HIDDEN_APIS ->
            I18n.get(Strings.CORE_PATCH_ALLOW_SYSTEM_APP_HIDDEN_APIS_TITLE)
        CorePatchOption.DISABLE_VERIFICATION_AGENT ->
            I18n.get(Strings.CORE_PATCH_DISABLE_VERIFICATION_AGENT_TITLE)
        CorePatchOption.DISABLE_DEVELOPER_VERIFICATION ->
            I18n.get(Strings.CORE_PATCH_DISABLE_DEVELOPER_VERIFICATION_TITLE)
    }

private fun CorePatchOption.summary(): String =
    when (this) {
        CorePatchOption.ALLOW_DOWNGRADE ->
            I18n.get(Strings.CORE_PATCH_ALLOW_DOWNGRADE_SUMMARY)
        CorePatchOption.BYPASS_MIN_SDK ->
            I18n.get(Strings.CORE_PATCH_BYPASS_MIN_SDK_SUMMARY)
        CorePatchOption.BYPASS_SIGNATURE_VERIFICATION ->
            I18n.get(Strings.CORE_PATCH_BYPASS_SIGNATURE_VERIFICATION_SUMMARY)
        CorePatchOption.BYPASS_RESOURCE_ARSC_RESTRICTIONS ->
            I18n.get(
                Strings.CORE_PATCH_BYPASS_RESOURCE_ARSC_RESTRICTIONS_SUMMARY,
            )
        CorePatchOption.ALLOW_SIGNATURE_MISMATCH ->
            I18n.get(Strings.CORE_PATCH_ALLOW_SIGNATURE_MISMATCH_SUMMARY)
        CorePatchOption.BYPASS_EXACT_SIGNATURE_MATCH ->
            I18n.get(Strings.CORE_PATCH_BYPASS_EXACT_SIGNATURE_MATCH_SUMMARY)
        CorePatchOption.USE_PREVIOUS_SIGNATURES ->
            I18n.get(Strings.CORE_PATCH_USE_PREVIOUS_SIGNATURES_SUMMARY)
        CorePatchOption.BYPASS_SHARED_USER ->
            I18n.get(Strings.CORE_PATCH_BYPASS_SHARED_USER_SUMMARY)
        CorePatchOption.ALLOW_SYSTEM_APP_HIDDEN_APIS ->
            I18n.get(
                Strings.CORE_PATCH_ALLOW_SYSTEM_APP_HIDDEN_APIS_SUMMARY,
            )
        CorePatchOption.DISABLE_VERIFICATION_AGENT ->
            I18n.get(Strings.CORE_PATCH_DISABLE_VERIFICATION_AGENT_SUMMARY)
        CorePatchOption.DISABLE_DEVELOPER_VERIFICATION ->
            I18n.get(
                Strings.CORE_PATCH_DISABLE_DEVELOPER_VERIFICATION_SUMMARY,
            )
    }
