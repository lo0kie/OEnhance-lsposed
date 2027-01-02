package com.lookie.oenhance.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lookie.oenhance.contract.AppLanguage
import com.lookie.oenhance.contract.AppPickerNameOrder
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.LsposedScope
import com.lookie.oenhance.contract.ScopeRestartContract
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.contract.SYSTEM_FRAMEWORK_PACKAGE
import com.lookie.oenhance.designsystem.AppGlyph
import com.lookie.oenhance.designsystem.OEnhanceIcon
import io.github.suqi8.coui.kmp.basic.Checkbox
import io.github.suqi8.coui.kmp.basic.HorizontalDivider
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.TagView
import io.github.suqi8.coui.kmp.basic.TagViewDefaults
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.layout.ListDialogDefaults
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
import io.github.suqi8.coui.kmp.theme.COUITheme
import java.util.concurrent.ConcurrentHashMap

@Immutable
internal data class ScopeRestartAppItem(
    val packageName: String,
    val title: String,
    val summary: String?,
    val icon: ImageBitmap?,
    val enabled: Boolean,
    val glyph: AppGlyph? = null,
    val tag: String? = null,
)

@Composable
internal fun ScopeRestartMultiChoiceDialog(
    show: Boolean,
    items: List<ScopeRestartAppItem>,
    checked: List<Boolean>,
    onCheckedChange: (index: Int, checked: Boolean) -> Unit,
    onSelectAllChange: (checked: Boolean) -> Unit,
    title: String,
    summary: String,
    positive: DialogButtonBarAction,
    negative: DialogButtonBarAction,
    onDismissRequest: () -> Unit,
) {
    val selectableIndexes =
        items.indices.filter { index ->
            val item = items[index]
            item.packageName.isNotEmpty() && item.enabled
        }
    val selectedCount =
        selectableIndexes.count { index ->
            checked.getOrElse(index) { false }
        }
    val selectAllState =
        when {
            selectableIndexes.isEmpty() -> ToggleableState.Off
            selectedCount == 0 -> ToggleableState.Off
            selectedCount == selectableIndexes.size -> ToggleableState.On
            else -> ToggleableState.Indeterminate
        }
    OverlayDialog(
        show = show,
        title = title,
        summary = summary,
        onDismissRequest = onDismissRequest,
        customContent = {
            val scrollState = rememberScrollState()
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState),
            ) {
                if (selectableIndexes.isNotEmpty()) {
                    ScopeRestartRow(
                        item =
                            ScopeRestartAppItem(
                                packageName = "",
                                title = I18n.get(Strings.UI_RESTART_SCOPE_SELECT_ALL),
                                summary = null,
                                icon = null,
                                enabled = true,
                                glyph = AppGlyph.SELECT_ALL,
                            ),
                        checked = selectAllState,
                        onCheckedChange = { value -> onSelectAllChange(value) },
                        showDivider = items.isNotEmpty(),
                    )
                }
                items.forEachIndexed { index, item ->
                    ScopeRestartRow(
                        item = item,
                        checked =
                            if (checked.getOrElse(index) { false }) {
                                ToggleableState.On
                            } else {
                                ToggleableState.Off
                            },
                        onCheckedChange = { value -> onCheckedChange(index, value) },
                        showDivider = index != items.lastIndex,
                    )
                }
            }
        },
    ) {
        DialogButtonBar(
            negative = negative,
            positive = positive,
        )
    }
}

@Composable
private fun ScopeRestartRow(
    item: ScopeRestartAppItem,
    checked: ToggleableState,
    onCheckedChange: (Boolean) -> Unit,
    showDivider: Boolean,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val labelColor =
        if (item.enabled) {
            COUITheme.colorScheme.labelPrimary
        } else {
            COUITheme.colorScheme.disabledNeutral
        }
    val summaryColor =
        if (item.enabled) {
            COUITheme.colorScheme.labelSecondary
        } else {
            COUITheme.colorScheme.disabledNeutral
        }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = ListDialogDefaults.ChoiceItemMinHeight)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        enabled = item.enabled,
                        role = Role.Checkbox,
                        onClick = { onCheckedChange(checked != ToggleableState.On) },
                    )
                    .padding(horizontal = ListDialogDefaults.ChoiceItemPaddingHorizontal),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (
                item.icon != null ||
                    item.glyph != null ||
                    item.packageName.isNotEmpty()
            ) {
                if (item.icon != null) {
                    Icon(
                        bitmap = item.icon,
                        contentDescription = null,
                        modifier =
                            Modifier
                                .padding(end = ListDialogDefaults.ChoiceItemIconMarginEnd)
                                .size(24.dp),
                        tint = Color.Unspecified,
                    )
                } else if (item.glyph != null) {
                    OEnhanceIcon(
                        glyph = item.glyph,
                        modifier =
                            Modifier.padding(
                                end = ListDialogDefaults.ChoiceItemIconMarginEnd,
                            ),
                        size = 24.dp,
                        enabled = item.enabled,
                    )
                } else {
                    OEnhanceIcon(
                        glyph = AppGlyph.DARK_SPLASH,
                        modifier =
                            Modifier.padding(
                                end = ListDialogDefaults.ChoiceItemIconMarginEnd,
                            ),
                        size = 24.dp,
                        enabled = item.enabled,
                    )
                }
            }
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(end = ListDialogDefaults.ChoiceItemTextMarginEnd)
                        .padding(vertical = ListDialogDefaults.ChoiceItemPaddingVertical),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.title,
                        modifier = Modifier.weight(1f, fill = false),
                        style = COUITheme.textStyles.headlineXS,
                        color = labelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    item.tag?.let { tag ->
                        TagView(
                            text = tag,
                            colors =
                                if (item.enabled) {
                                    TagViewDefaults.tagViewColors()
                                } else {
                                    TagViewDefaults.tagViewColors(
                                        containerColor = Color.Transparent,
                                        contentColor = COUITheme.colorScheme.disabledNeutral,
                                        strokeColor = COUITheme.colorScheme.disabledNeutral,
                                    )
                                },
                            strokeWidth = if (item.enabled) 0.dp else 1.dp,
                        )
                    }
                }
                item.summary?.let { summary ->
                    Text(
                        modifier =
                            Modifier.padding(
                                top = ListDialogDefaults.ChoiceItemSummarySpacing,
                            ),
                        text = summary,
                        style = COUITheme.textStyles.bodyM,
                        color = summaryColor,
                    )
                }
            }
            Checkbox(
                state = checked,
                onClick = null,
                modifier = Modifier.padding(vertical = ListDialogDefaults.ChoiceItemPaddingVertical),
                enabled = item.enabled,
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier =
                    Modifier.padding(
                        horizontal = ListDialogDefaults.ChoiceItemPaddingHorizontal,
                    ),
                color = COUITheme.colorScheme.divider,
            )
        }
    }
}

internal class ScopeRestartAppLoader(context: Context) {
    private val applicationContext = context.applicationContext
    private val packageManager = applicationContext.packageManager
    private val cache = ConcurrentHashMap<CacheKey, CachedScopeApp>()

    fun load(
        packages: List<String>,
        selectedScopePackages: Set<String>,
    ): List<ScopeRestartAppItem> {
        if (packages.isEmpty()) {
            return listOf(
                ScopeRestartAppItem(
                    packageName = "",
                    title = I18n.get(Strings.UI_RESTART_SCOPE_EMPTY),
                    summary = null,
                    icon = null,
                    enabled = false,
                ),
            )
        }
        val language = I18n.currentLanguage
        return packages
            .map { packageName ->
            val key = CacheKey(packageName, language)
            val app =
                cache.getOrPut(key) {
                    loadApplication(packageName)
                }
            val restartable = ScopeRestartContract.isRestartable(packageName)
            val unsafe = packageName in ScopeRestartContract.UNSAFE_RESTART_PACKAGES
            val selectedInManager = packageName in selectedScopePackages
            val scopeLabel =
                LsposedScope.entries
                    .firstOrNull { it.identifier == packageName }
                    ?.scopeDisplayName()
            val title =
                when {
                    scopeLabel != null -> scopeLabel
                    packageName == SYSTEM_FRAMEWORK_PACKAGE ->
                        I18n.get(Strings.UI_RESTART_SCOPE_SYSTEM_FRAMEWORK)
                    else -> app.label ?: packageName
                }
            val summary = itemSummary(packageName, restartable, unsafe)
            val tag = itemTag(restartable, unsafe, selectedInManager)
            ScopeRestartAppItem(
                packageName = packageName,
                title = title,
                summary = summary,
                icon = app.icon,
                enabled = restartable && selectedInManager,
                tag = tag,
            )
        }
            .sortedWith(restartScopeNameComparator())
    }

    private fun itemSummary(
        packageName: String,
        restartable: Boolean,
        unsafe: Boolean,
    ): String =
        when {
            unsafe -> I18n.get(Strings.UI_RESTART_SCOPE_SHARED_NETWORK_STACK)
            packageName in ScopeRestartContract.PROTECTED_PACKAGES ->
                I18n.format(
                    Strings.UI_RESTART_SCOPE_PROTECTED,
                    "package" to packageName,
                )
            !restartable ->
                I18n.format(
                    Strings.UI_RESTART_SCOPE_UNSUPPORTED,
                    "package" to packageName,
                )
            else -> packageName
        }

    private fun itemTag(
        restartable: Boolean,
        unsafe: Boolean,
        selectedInManager: Boolean,
    ): String? =
        when {
            unsafe -> I18n.get(Strings.UI_RESTART_SCOPE_NOT_RESTARTABLE_TAG)
            restartable && !selectedInManager ->
                I18n.get(Strings.UI_RESTART_SCOPE_UNCHECKED_TAG)
            else -> null
        }

    private fun restartScopeNameComparator(): Comparator<ScopeRestartAppItem> =
        AppPickerNameOrder.comparator(
            sortKey = { item -> AppPickerNameOrder.sortKey(item.title, appNameRomanizer) },
            label = { item -> item.title },
            tieBreak = { item -> item.packageName },
        )

    fun unavailable(): List<ScopeRestartAppItem> =
        listOf(
            ScopeRestartAppItem(
                packageName = "",
                title = I18n.get(Strings.UI_RESTART_SCOPE_SCOPE_UNAVAILABLE),
                summary = null,
                icon = null,
                enabled = false,
            ),
        )

    private fun loadApplication(packageName: String): CachedScopeApp {
        val applicationInfo =
            runCatching {
                    packageManager.getApplicationInfo(packageName, 0)
                }
                .getOrNull()
                ?: return CachedScopeApp()
        val label =
            runCatching {
                    applicationInfo
                        .loadLabel(packageManager)
                        .toString()
                        .takeIf { value -> value.isNotBlank() }
                }
                .getOrNull()
        val icon =
            runCatching {
                    applicationInfo
                        .loadIcon(packageManager)
                        .toImageBitmap()
                }
                .getOrNull()
        return CachedScopeApp(
            label = label,
            icon = icon,
        )
    }

    private data class CacheKey(
        val packageName: String,
        val language: AppLanguage,
    )

    private data class CachedScopeApp(
        val label: String? = null,
        val icon: ImageBitmap? = null,
    )
}

private fun Drawable.toImageBitmap(): ImageBitmap {
    val size = SCOPE_APP_ICON_SIZE_PX
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, size, size)
    draw(canvas)
    return bitmap.asImageBitmap()
}

private const val SCOPE_APP_ICON_SIZE_PX = 128
