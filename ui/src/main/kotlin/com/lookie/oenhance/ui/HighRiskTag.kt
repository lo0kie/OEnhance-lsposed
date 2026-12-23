package com.lookie.oenhance.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import io.github.suqi8.coui.kmp.basic.TagView
import io.github.suqi8.coui.kmp.basic.TagViewDefaults
import io.github.suqi8.coui.kmp.theme.COUITheme

@Composable
internal fun HighRiskTag(modifier: Modifier = Modifier) {
    TagView(
        text = I18n.get(Strings.CORE_PATCH_HIGH_RISK_TAG),
        modifier = modifier,
        colors =
            TagViewDefaults.tagViewColors(
                containerColor = COUITheme.colorScheme.error,
                contentColor = COUITheme.colorScheme.onError,
            ),
    )
}
