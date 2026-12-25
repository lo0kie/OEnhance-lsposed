package com.lookie.oenhance.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.DashboardSnapshot
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.designsystem.AppGlyph
import com.lookie.oenhance.designsystem.imageVector
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.Switch
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TopTips
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.COUILayoutGrid
import io.github.suqi8.coui.kmp.utils.CouiHapticEffect
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.rememberCouiHaptic
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic

@Composable
fun CorePatchScreen(
    state: DashboardSnapshot,
    moduleActive: Boolean?,
    onOptionChange: (CorePatchOption, Boolean) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val scrollBehavior = COUIScrollBehavior()
    val controlsEnabled = moduleActive == true
    val corePatchEnabled = controlsEnabled && state.settings.corePatchEnabled
    val title = I18n.get(Strings.FEATURE_CORE_PATCH_TITLE)
    var showUpstreamReferenceDialog by rememberSaveable { mutableStateOf(false) }

    UpstreamReferenceDialog(
        show = showUpstreamReferenceDialog,
        repository = "LSPosed/CorePatch",
        onDismissRequest = { showUpstreamReferenceDialog = false },
    )
    OEnhancePageScaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { material ->
            OEnhanceTopAppBar(
                title = title,
                largeTitle = title,
                scrollBehavior = scrollBehavior,
                material = material,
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
                actions = {
                    IconButton(
                        onClick = { showUpstreamReferenceDialog = true },
                        material = true,
                    ) {
                        Icon(
                            imageVector = AppGlyph.UPSTREAM_REFERENCE.imageVector(),
                            contentDescription = I18n.get(Strings.UPSTREAM_REFERENCE_TITLE),
                        )
                    }
                },
            )
        },
    ) { paddingValues, _ ->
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
                    .padding(paddingValues),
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
            PreferenceCategory(title = title)
            SectionCard {
                item(key = "core_patch_enabled") {
                    SwitchPreference(
                        checked = state.settings.corePatchEnabled,
                        onCheckedChange = { enabled ->
                            if (controlsEnabled) {
                                onEnabledChange(enabled)
                            }
                        },
                        title = I18n.get(Strings.CORE_PATCH_MASTER_TITLE),
                        enabled = controlsEnabled,
                    )
                }
            }
            CorePatchSection.entries.forEach { section ->
                PreferenceCategory(title = section.title())
                SectionCard {
                    section.options.forEach { option ->
                        item(key = option) {
                            CorePatchOptionPreference(
                                option = option,
                                checked =
                                    state.settings.isCorePatchOptionSelected(
                                        option,
                                    ),
                                onCheckedChange = { enabled ->
                                    if (corePatchEnabled) {
                                        onOptionChange(option, enabled)
                                    }
                                },
                                enabled =
                                    corePatchEnabled &&
                                        option.requiredOptions.all { required ->
                                            state.settings.isCorePatchOptionSelected(
                                                required,
                                            )
                                        },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CorePatchOptionPreference(
    option: CorePatchOption,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean,
) {
    if (option.showsHighRiskTag()) {
        HighRiskSwitchPreference(
            checked = checked,
            onCheckedChange = onCheckedChange,
            title = option.title(),
            summary = option.summary(),
            enabled = enabled,
        )
    } else {
        SwitchPreference(
            checked = checked,
            onCheckedChange = onCheckedChange,
            title = option.title(),
            summary = option.summary(),
            enabled = enabled,
        )
    }
}

@Composable
private fun HighRiskSwitchPreference(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    summary: String,
    enabled: Boolean,
) {
    val haptic = rememberCouiHaptic()
    val colors = COUITheme.colorScheme
    val titleColor = if (enabled) colors.labelPrimary else colors.labelTertiary
    val summaryColor = if (enabled) colors.labelSecondary else colors.labelTertiary
    val toggle = {
        if (enabled) {
            onCheckedChange(!checked)
            haptic(CouiHapticEffect.Switch)
        }
    }
    BasicComponent(
        onClick = toggle,
        role = Role.Switch,
        enabled = enabled,
        endActions = {
            Switch(
                checked = checked,
                onCheckedChange = { next ->
                    if (enabled) {
                        onCheckedChange(next)
                        haptic(CouiHapticEffect.Switch)
                    }
                },
                enabled = enabled,
            )
        },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = COUITheme.textStyles.headlineXS,
                color = titleColor,
            )
            HighRiskTag()
        }
        Text(
            text = summary,
            style = COUITheme.textStyles.bodyS,
            color = summaryColor,
        )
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
            CorePatchOption.BYPASS_EXACT_SIGNATURE_MATCH,
            CorePatchOption.ALLOW_SIGNATURE_MISMATCH,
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

private fun CorePatchOption.showsHighRiskTag(): Boolean =
    this == CorePatchOption.BYPASS_SIGNATURE_VERIFICATION ||
        this == CorePatchOption.USE_PREVIOUS_SIGNATURES
