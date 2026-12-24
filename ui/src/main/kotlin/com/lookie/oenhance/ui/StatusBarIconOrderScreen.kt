package com.lookie.oenhance.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.lookie.oenhance.contract.DEFAULT_STATUS_BAR_ICON_ORDER
import com.lookie.oenhance.contract.DashboardSnapshot
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.contract.orderStatusBarIconSlots
import com.lookie.oenhance.designsystem.AppGlyph
import com.lookie.oenhance.designsystem.OEnhanceIcon
import com.lookie.oenhance.designsystem.imageVector
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.CardListPosition
import io.github.suqi8.coui.kmp.basic.HorizontalDivider
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.TagView
import io.github.suqi8.coui.kmp.basic.TagViewDefaults
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TopTips
import io.github.suqi8.coui.kmp.basic.VerticalDivider
import io.github.suqi8.coui.kmp.basic.cardListPositionOf
import io.github.suqi8.coui.kmp.effect.LocalMaterialPageColor
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.squircle.squircleSurface
import io.github.suqi8.coui.kmp.theme.COUIRoundCorner
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.LocalContentColor
import io.github.suqi8.coui.kmp.utils.COUILayoutGrid
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun StatusBarIconOrderScreen(
    state: DashboardSnapshot,
    moduleActive: Boolean?,
    onEnabledChange: (Boolean) -> Unit,
    onOnlyVisibleChange: (Boolean) -> Unit,
    onOrderChange: (List<String>, Set<String>) -> Unit,
    onHiddenChange: (String, Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = COUIScrollBehavior()
    val settings = state.settings
    val controlsEnabled = moduleActive == true
    val orderControlsEnabled =
        controlsEnabled && settings.statusBarIconSortEnabled
    val restoreEnabled =
        orderControlsEnabled && settings.statusBarIconOrder.isNotEmpty()
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var actionSlot by remember { mutableStateOf<String?>(null) }
    val title = I18n.get(Strings.FEATURE_STATUS_BAR_ICON_SORT_TITLE)
    val allSlots =
        remember(settings.statusBarIconOrder) {
            orderStatusBarIconSlots(
                current = DEFAULT_STATUS_BAR_ICON_ORDER,
                configured = settings.statusBarIconOrder,
            )
        }
    val visibleSlots = state.statusBarVisibleIconSlots
    val slots =
        remember(
            allSlots,
            settings.statusBarIconOnlyVisibleEnabled,
            visibleSlots,
        ) {
            if (
                settings.statusBarIconOnlyVisibleEnabled &&
                    visibleSlots.isNotEmpty()
            ) {
                allSlots.filter { slot -> slot in visibleSlots }
            } else {
                allSlots
            }
        }
    val context = LocalContext.current
    val iconLoader =
        remember(context) {
            StatusBarSlotIconLoader(context.applicationContext)
        }
    var slotIcons by remember { mutableStateOf<Map<String, ImageBitmap>>(emptyMap()) }
    LaunchedEffect(iconLoader, slots.toSet()) {
        slotIcons =
            withContext(Dispatchers.IO) {
                iconLoader.load(slots)
            }
    }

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
                        onClick = { showRestoreConfirm = true },
                        enabled = restoreEnabled,
                        material = restoreEnabled,
                    ) {
                        Icon(
                            imageVector = AppGlyph.UPDATE.imageVector(),
                            contentDescription =
                                I18n.get(
                                    Strings.STATUS_BAR_SORT_RESTORE_DEFAULT,
                                ),
                            tint =
                                if (restoreEnabled) {
                                    LocalContentColor.current
                                } else {
                                    COUITheme.colorScheme.disabledNeutral
                                },
                        )
                    }
                },
            )
        },
    ) { paddingValues, _ ->
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = paddingValues,
            flingBehavior = rememberCOUIFlingBehavior(),
        ) {
            item(key = "module_disabled_tip") {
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
            }
            item(key = "status_bar_icon_sort_enabled") {
                Card(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = COUILayoutGrid.CardMarginHorizontal)
                            .padding(bottom = COUILayoutGrid.CardMarginHorizontal),
                ) {
                    CardListGroup {
                        item(key = "status_bar_icon_sort_enabled") {
                            SwitchPreference(
                                checked = settings.statusBarIconSortEnabled,
                                onCheckedChange = { enabled ->
                                    if (controlsEnabled) {
                                        onEnabledChange(enabled)
                                    }
                                },
                                title =
                                    I18n.get(
                                        Strings.STATUS_BAR_SORT_ENABLED,
                                    ),
                                summary =
                                    I18n.get(
                                        Strings.FEATURE_STATUS_BAR_ICON_SORT_SUMMARY,
                                    ),
                                enabled = controlsEnabled,
                            )
                        }
                        item(key = "status_bar_icon_sort_only_visible") {
                            SwitchPreference(
                                checked =
                                    settings.statusBarIconOnlyVisibleEnabled,
                                onCheckedChange = { enabled ->
                                    if (controlsEnabled) {
                                        onOnlyVisibleChange(enabled)
                                    }
                                },
                                title =
                                    I18n.get(
                                        Strings.STATUS_BAR_SORT_ONLY_VISIBLE,
                                    ),
                                summary =
                                    I18n.get(
                                        Strings.STATUS_BAR_SORT_ONLY_VISIBLE_SUMMARY,
                                    ),
                                enabled = controlsEnabled,
                            )
                        }
                    }
                }
            }
            item(key = "status_bar_sort_category") {
                PreferenceCategory(title = I18n.get(Strings.STATUS_BAR_SORT_CATEGORY))
            }
            itemsIndexed(
                items = slots,
                key = { _, slot -> slot },
            ) { index, slot ->
                StatusBarIconOrderRow(
                    slot = slot,
                    index = index,
                    count = slots.size,
                    enabled = orderControlsEnabled,
                    adjusted =
                        slot in settings.statusBarIconMovedSlots &&
                            DEFAULT_STATUS_BAR_ICON_ORDER.indexOf(slot) !=
                            allSlots.indexOf(slot),
                    hidden = slot in settings.statusBarIconHiddenSlots,
                    icon = slotIcons[slot],
                    onMoveUp = {
                        val previousSlot = slots.getOrNull(index - 1)
                        if (previousSlot != null) {
                            val nextOrder =
                                movedOrder(
                                    allSlots,
                                    allSlots.indexOf(slot),
                                    allSlots.indexOf(previousSlot),
                                )
                            onOrderChange(
                                nextOrder,
                                movedSlotsAfterMove(
                                    current = settings.statusBarIconMovedSlots,
                                    movedSlot = slot,
                                    order = nextOrder,
                                ),
                            )
                        }
                    },
                    onMoveDown = {
                        val nextSlot = slots.getOrNull(index + 1)
                        if (nextSlot != null) {
                            val nextOrder =
                                movedOrder(
                                    allSlots,
                                    allSlots.indexOf(slot),
                                    allSlots.indexOf(nextSlot),
                                )
                            onOrderChange(
                                nextOrder,
                                movedSlotsAfterMove(
                                    current = settings.statusBarIconMovedSlots,
                                    movedSlot = slot,
                                    order = nextOrder,
                                ),
                            )
                        }
                    },
                    onActionsClick = {
                        if (orderControlsEnabled) {
                            actionSlot = slot
                        }
                    },
                )
            }
        }
        ConfirmationDialog(
            show = showRestoreConfirm,
            title =
                I18n.get(
                    Strings.STATUS_BAR_SORT_RESTORE_DEFAULT,
                ),
            summary =
                I18n.get(
                    Strings.STATUS_BAR_SORT_RESTORE_DEFAULT_SUMMARY,
                ),
            confirmText =
                I18n.get(
                    Strings.STATUS_BAR_SORT_RESTORE_DEFAULT,
                ),
            destructive = true,
            onDismissRequest = { showRestoreConfirm = false },
            onConfirm = {
                showRestoreConfirm = false
                if (orderControlsEnabled) {
                    onOrderChange(emptyList(), emptySet())
                }
            },
        )
        val selectedSlot = actionSlot
        val selectedHidden =
            selectedSlot != null && selectedSlot in settings.statusBarIconHiddenSlots
        val selectedAtDefault =
            selectedSlot != null &&
                DEFAULT_STATUS_BAR_ICON_ORDER.indexOf(selectedSlot) ==
                allSlots.indexOf(selectedSlot)
        val toggleHidden: () -> Unit = {
            val slot = actionSlot
            actionSlot = null
            if (slot != null && orderControlsEnabled) {
                onHiddenChange(
                    slot,
                    slot !in settings.statusBarIconHiddenSlots,
                )
            }
        }
        val restoreDefault: () -> Unit = {
            val slot = actionSlot
            actionSlot = null
            if (
                slot != null &&
                    orderControlsEnabled &&
                    DEFAULT_STATUS_BAR_ICON_ORDER.indexOf(slot) !=
                    allSlots.indexOf(slot)
            ) {
                val nextOrder = restoredSlotOrder(allSlots, slot)
                onOrderChange(
                    nextOrder,
                    movedSlotsAfterRestore(
                        current = settings.statusBarIconMovedSlots,
                        restoredSlot = slot,
                        order = nextOrder,
                    ),
                )
            }
        }
        OverlayDialog(
            show = selectedSlot != null,
            title =
                selectedSlot?.let { slot ->
                    I18n.get("status_bar_sort.slot.$slot")
                }.orEmpty(),
            onDismissRequest = { actionSlot = null },
        ) {
            DialogButtonBar(
                negative =
                    DialogButtonBarAction(
                        text =
                            I18n.get(
                                if (selectedHidden) {
                                    Strings.STATUS_BAR_SORT_SHOW
                                } else {
                                    Strings.STATUS_BAR_SORT_HIDE
                                },
                            ),
                        enabled = selectedSlot != null,
                        onClick = toggleHidden,
                    ),
                positive =
                    DialogButtonBarAction(
                        text =
                            I18n.get(
                                Strings.STATUS_BAR_SORT_RESTORE_DEFAULT_ACTION,
                            ),
                        enabled = selectedSlot != null && !selectedAtDefault,
                        recommended = true,
                        onClick = restoreDefault,
                    ),
            )
        }
    }
}

@Composable
private fun StatusBarIconOrderRow(
    slot: String,
    index: Int,
    count: Int,
    enabled: Boolean,
    adjusted: Boolean,
    hidden: Boolean,
    icon: ImageBitmap?,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onActionsClick: () -> Unit,
) {
    val position = cardListPositionOf(index, count)
    val colors = CardDefaults.defaultColors()
    val outerPageColor = LocalMaterialPageColor.current
    val contentColors = COUITheme.colorScheme
    val titleColor =
        if (enabled) contentColors.labelPrimary else contentColors.disabledNeutral
    val summaryColor =
        if (enabled) contentColors.labelSecondary else contentColors.disabledNeutral
    val cornerRadius = CardDefaults.CornerRadius
    val surfaceModifier =
        when (position) {
            CardListPosition.Head ->
                Modifier.squircleSurface(
                    color = colors.color,
                    topStart = cornerRadius,
                    topEnd = cornerRadius,
                    bottomEnd = 0.dp,
                    bottomStart = 0.dp,
                    weight = COUIRoundCorner.Normal.Weight,
                )
            CardListPosition.Tail ->
                Modifier.squircleSurface(
                    color = colors.color,
                    topStart = 0.dp,
                    topEnd = 0.dp,
                    bottomEnd = cornerRadius,
                    bottomStart = cornerRadius,
                    weight = COUIRoundCorner.Normal.Weight,
                )
            CardListPosition.Full ->
                Modifier.squircleSurface(
                    color = colors.color,
                    cornerRadius = cornerRadius,
                    weight = COUIRoundCorner.Normal.Weight,
                )
            CardListPosition.Middle,
            CardListPosition.None,
            -> Modifier.background(colors.color)
        }
    CompositionLocalProvider(
        LocalContentColor provides colors.contentColor,
        LocalMaterialPageColor provides
            if (colors.color.alpha >= 1f) {
                colors.color
            } else {
                outerPageColor
            },
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = COUILayoutGrid.CardMarginHorizontal),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .then(surfaceModifier),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicComponent(
                    modifier = Modifier.weight(1f),
                    enabled = enabled,
                    cardListPosition = position,
                    onClick = if (enabled) onActionsClick else null,
                    startAction = {
                        if (icon != null) {
                            Icon(
                                bitmap = icon,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                                tint =
                                    if (enabled) {
                                        LocalContentColor.current
                                    } else {
                                        COUITheme.colorScheme.disabledNeutral
                                    },
                            )
                        } else {
                            OEnhanceIcon(
                                glyph = AppGlyph.STATUS_BAR_ICON_SORT,
                                enabled = enabled,
                            )
                        }
                    },
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = I18n.get("status_bar_sort.slot.$slot"),
                            style = COUITheme.textStyles.headlineXS,
                            color = titleColor,
                        )
                        if (adjusted) {
                            TagView(
                                text =
                                    I18n.get(
                                        Strings.STATUS_BAR_SORT_ADJUSTED_TAG,
                                    ),
                            )
                        }
                        if (hidden) {
                            TagView(
                                text =
                                    I18n.get(
                                        Strings.STATUS_BAR_SORT_HIDDEN_TAG,
                                    ),
                                colors =
                                    TagViewDefaults.tagViewColors(
                                        containerColor = Color.Transparent,
                                        contentColor = COUITheme.colorScheme.primary,
                                        strokeColor = COUITheme.colorScheme.primary,
                                    ),
                                strokeWidth = 1.dp,
                            )
                        }
                    }
                    Text(
                        text = slot,
                        style = COUITheme.textStyles.bodyS,
                        color = summaryColor,
                    )
                }
                Row(
                    modifier = Modifier.padding(end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VerticalDivider(
                        modifier =
                            Modifier
                                .padding(end = 16.dp)
                                .height(22.dp),
                        thickness = 1.dp,
                        color = COUITheme.colorScheme.divider,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onMoveUp,
                            enabled = enabled && index > 0,
                            material = true,
                        ) {
                            OEnhanceIcon(
                                glyph = AppGlyph.ARROW_UP,
                                enabled = enabled && index > 0,
                            )
                        }
                        IconButton(
                            onClick = onMoveDown,
                            enabled = enabled && index < count - 1,
                            material = true,
                        ) {
                            OEnhanceIcon(
                                glyph = AppGlyph.ARROW_DOWN,
                                enabled = enabled && index < count - 1,
                            )
                        }
                    }
                }
            }
            if (index < count - 1) {
                HorizontalDivider(
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp),
                )
            }
        }
    }
}

private fun movedOrder(
    slots: List<String>,
    from: Int,
    to: Int,
): List<String> {
    if (from !in slots.indices || to !in slots.indices) return slots
    return slots.toMutableList().apply {
        val slot = removeAt(from)
        add(to, slot)
    }
}

private fun restoredSlotOrder(
    slots: List<String>,
    slot: String,
): List<String> {
    val currentIndex = slots.indexOf(slot)
    val defaultIndex = DEFAULT_STATUS_BAR_ICON_ORDER.indexOf(slot)
    if (currentIndex < 0 || defaultIndex < 0) return slots
    return slots.toMutableList().apply {
        removeAt(currentIndex)
        add(defaultIndex.coerceAtMost(size), slot)
    }
}

private fun movedSlotsAfterMove(
    current: Set<String>,
    movedSlot: String,
    order: List<String>,
): Set<String> =
    (current + movedSlot).filterTo(linkedSetOf()) { slot ->
        val index = order.indexOf(slot)
        index >= 0 && DEFAULT_STATUS_BAR_ICON_ORDER.indexOf(slot) != index
    }

private fun movedSlotsAfterRestore(
    current: Set<String>,
    restoredSlot: String,
    order: List<String>,
): Set<String> =
    current.filterTo(linkedSetOf()) { slot ->
        if (slot == restoredSlot) {
            false
        } else {
            val index = order.indexOf(slot)
            index >= 0 &&
                DEFAULT_STATUS_BAR_ICON_ORDER.indexOf(slot) != index
        }
    }
