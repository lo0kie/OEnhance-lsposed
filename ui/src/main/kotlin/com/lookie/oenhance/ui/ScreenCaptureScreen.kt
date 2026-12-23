package com.lookie.oenhance.ui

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.lookie.oenhance.contract.DashboardSnapshot
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.designsystem.AppGlyph
import com.lookie.oenhance.designsystem.imageVector
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.TopTips
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.utils.COUILayoutGrid
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic

@Composable
fun ScreenCaptureScreen(
    state: DashboardSnapshot,
    moduleActive: Boolean?,
    onEnabledChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val scrollBehavior = COUIScrollBehavior()
    val controlsEnabled = moduleActive == true
    val title = I18n.get(Strings.FEATURE_ALLOW_SCREEN_CAPTURE_TITLE)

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
                    .padding(paddingValues)
                    .padding(
                        top = COUILayoutGrid.GutterExpanded,
                        bottom = COUILayoutGrid.MarginLarge,
                    ),
        ) {
            TopTips(
                title = I18n.get(Strings.UPSTREAM_REFERENCE_TITLE),
                text =
                    I18n.format(
                        Strings.UPSTREAM_REFERENCE_SUMMARY,
                        "repository" to "muort521/screenshot",
                    ),
                visible = true,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            top = COUILayoutGrid.CardMarginHorizontal,
                        )
                        .padding(
                            horizontal =
                                COUILayoutGrid.CardMarginHorizontal,
                        )
                        .padding(
                            bottom = COUILayoutGrid.CardMarginHorizontal,
                        ),
            )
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
            PreferenceCategory(title = I18n.get(Strings.SCREEN_CAPTURE_CATEGORY))
            Card(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = COUILayoutGrid.CardMarginHorizontal)
                        .padding(bottom = COUILayoutGrid.CardMarginHorizontal),
            ) {
                CardListGroup {
                    item(key = "allow_screen_capture") {
                        SwitchPreference(
                            checked = state.settings.allowScreenCaptureEnabled,
                            onCheckedChange = { enabled ->
                                if (controlsEnabled) {
                                    onEnabledChange(enabled)
                                }
                            },
                            title = title,
                            summary =
                                I18n.get(
                                    Strings.FEATURE_ALLOW_SCREEN_CAPTURE_SUMMARY,
                                ),
                            enabled = controlsEnabled,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(COUILayoutGrid.GutterExpanded))
        }
    }
}
