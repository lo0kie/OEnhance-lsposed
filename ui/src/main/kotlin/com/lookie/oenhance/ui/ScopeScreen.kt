package com.lookie.oenhance.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.lookie.oenhance.contract.AppPickerNameOrder
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.LsposedScope
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.designsystem.AppGlyph
import com.lookie.oenhance.designsystem.OEnhanceIcon
import com.lookie.oenhance.designsystem.imageVector
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.Checkbox
import io.github.suqi8.coui.kmp.basic.FloatingActionButton
import io.github.suqi8.coui.kmp.basic.FloatingActionButtonDefaults
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.PullToRefresh
import io.github.suqi8.coui.kmp.basic.TagView
import io.github.suqi8.coui.kmp.basic.TagViewDefaults
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.basic.Check
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.COUILayoutGrid
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
private data class ScopeItem(
    val scope: LsposedScope,
    val title: String,
    val summary: String,
    val sortKey: String,
    val icon: ImageBitmap?,
)

@Composable
fun ScopeScreen(
    selectedScopes: Set<LsposedScope>,
    scopeAvailability: Boolean,
    onRequestScopes: (Collection<LsposedScope>) -> Boolean,
    onRefreshScopes: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var items by
        remember {
            mutableStateOf(
                LsposedScope.entries
                    .map { scope ->
                        ScopeItem(
                            scope = scope,
                            title = scope.label(),
                            summary = scope.identifier,
                            sortKey = AppPickerNameOrder.sortKey(scope.label()),
                            icon = null,
                        )
                    }
                    .sortedBy { item -> item.title },
            )
        }
    var isRefreshing by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(context, refreshKey) {
        try {
            items = withContext(Dispatchers.IO) { loadScopeItems(context) }
        } finally {
            isRefreshing = false
        }
    }
    var pendingScopes by remember { mutableStateOf(emptySet<LsposedScope>()) }
    val pendingSelection = pendingScopes.filterTo(mutableSetOf()) { it !in selectedScopes }
    val scrollBehavior = COUIScrollBehavior()
    val scrollState = rememberScrollState()

    OEnhancePageScaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { material ->
            OEnhanceTopAppBar(
                title = I18n.get(Strings.UI_SCOPE_PAGE_TITLE),
                subtitle =
                    I18n.format(
                        Strings.UI_SCOPE_PAGE_SUBTITLE,
                        "selected" to selectedScopes.size.toString(),
                        "total" to LsposedScope.entries.size.toString(),
                    ),
                hideSubtitleOnCollapse = true,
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
        PullToRefresh(
            isRefreshing = isRefreshing,
            onRefresh = {
                if (!isRefreshing) {
                    isRefreshing = true
                    onRefreshScopes()
                    refreshKey++
                }
            },
            modifier = Modifier.fillMaxSize(),
            contentPadding = paddingValues,
            topAppBarScrollBehavior = scrollBehavior,
            refreshTexts = pullRefreshTexts(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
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
                            bottom =
                                FloatingActionButtonDefaults.MinHeight +
                                    COUILayoutGrid.CardMarginHorizontal,
                        ),
            ) {
                Card(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = COUILayoutGrid.CardMarginHorizontal)
                            .padding(bottom = COUILayoutGrid.CardMarginHorizontal),
                ) {
                    CardListGroup {
                        items.forEach { item ->
                            item(key = item.scope) {
                                ScopeRow(
                                    item = item,
                                    checked = item.scope in selectedScopes,
                                    pending = item.scope in pendingSelection,
                                    enabled = item.scope !in selectedScopes && scopeAvailability,
                                    onToggle = {
                                        pendingScopes =
                                            if (item.scope in pendingScopes) {
                                                pendingScopes - item.scope
                                            } else {
                                                pendingScopes + item.scope
                                            }
                                    },
                                )
                            }
                        }
                    }
                }
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
            ) {
                FloatingActionButton(
                    onClick = {
                        if (pendingSelection.isNotEmpty() && onRequestScopes(pendingSelection)) {
                            pendingScopes = emptySet()
                        }
                    },
                    modifier =
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(
                                end = COUILayoutGrid.CardMarginHorizontal,
                            ),
                    visible = pendingSelection.isNotEmpty(),
                    material = false,
                ) {
                    Icon(
                        imageVector = COUIIcons.Basic.Check,
                        contentDescription =
                            I18n.format(
                                Strings.UI_SCOPE_REQUEST_ACTION,
                                "count" to pendingSelection.size.toString(),
                            ),
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun ScopeRow(
    item: ScopeItem,
    checked: Boolean,
    pending: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    val colors = COUITheme.colorScheme
    val titleColor = if (enabled) colors.labelPrimary else colors.disabledNeutral
    val summaryColor = if (enabled) colors.labelSecondary else colors.disabledNeutral
    BasicComponent(
        onClick = onToggle,
        role = Role.Checkbox,
        enabled = enabled,
        startAction = {
            if (item.icon != null) {
                Icon(
                    bitmap = item.icon,
                    contentDescription = null,
                    modifier =
                        Modifier
                            .size(24.dp)
                            .alpha(if (enabled) 1f else DISABLED_ICON_ALPHA),
                    tint = Color.Unspecified,
                )
            } else {
                OEnhanceIcon(
                    glyph = AppGlyph.DARK_SPLASH,
                    size = 24.dp,
                    enabled = enabled,
                )
            }
        },
        endActions = {
            if (checked) {
                TagView(
                    text = I18n.get(Strings.UI_SCOPE_CHECKED_TAG),
                    colors = TagViewDefaults.tagViewColors(),
                )
            } else {
                Checkbox(
                    state = if (pending) ToggleableState.On else ToggleableState.Off,
                    onClick = null,
                    enabled = enabled,
                )
            }
        },
    ) {
        Text(
            text = item.title,
            style = COUITheme.textStyles.headlineXS,
            color = titleColor,
        )
        Text(
            text = item.summary,
            style = COUITheme.textStyles.bodyS,
            color = summaryColor,
        )
    }
}

private fun loadScopeItems(context: Context): List<ScopeItem> {
    val packageManager = context.applicationContext.packageManager
    return LsposedScope.entries
        .map { scope ->
            val icon =
                runCatching {
                        packageManager
                            .getApplicationInfo(scope.identifier, 0)
                            .loadIcon(packageManager)
                            .toImageBitmap()
                    }
                    .getOrNull()
            ScopeItem(
                scope = scope,
                title = scope.label(),
                summary = scope.identifier,
                sortKey = AppPickerNameOrder.sortKey(scope.label(), appNameRomanizer),
                icon = icon,
            )
        }
        .sortedWith(scopeNameComparator())
}

private fun scopeNameComparator(): Comparator<ScopeItem> =
    AppPickerNameOrder.comparator(
        sortKey = { item -> item.sortKey },
        label = { item -> item.title },
        tieBreak = { item -> item.scope.identifier },
    )

private fun Drawable.toImageBitmap(): ImageBitmap {
    val bitmap =
        Bitmap.createBitmap(
            SCOPE_APP_ICON_SIZE_PX,
            SCOPE_APP_ICON_SIZE_PX,
            Bitmap.Config.ARGB_8888,
        )
    val canvas = Canvas(bitmap)
    setBounds(0, 0, SCOPE_APP_ICON_SIZE_PX, SCOPE_APP_ICON_SIZE_PX)
    draw(canvas)
    return bitmap.asImageBitmap()
}

private const val SCOPE_APP_ICON_SIZE_PX = 128

private const val DISABLED_ICON_ALPHA = 0.38f

private fun LsposedScope.label(): String =
    I18n.get(
        when (this) {
            LsposedScope.SYSTEM_FRAMEWORK -> Strings.SCOPE_SYSTEM_FRAMEWORK
            LsposedScope.SYSTEM_UI -> Strings.SCOPE_SYSTEM_UI
            LsposedScope.LAUNCHER -> Strings.SCOPE_LAUNCHER
            LsposedScope.SETTINGS -> Strings.SCOPE_SETTINGS
            LsposedScope.PACKAGE_INSTALLER -> Strings.SCOPE_PACKAGE_INSTALLER
            LsposedScope.SUBSYSTEM -> Strings.SCOPE_SUBSYSTEM
            LsposedScope.NETWORK_SERVICE -> Strings.SCOPE_NETWORK_SERVICE
            LsposedScope.SCREENSHOT -> Strings.SCOPE_SCREENSHOT
            LsposedScope.APP_PLATFORM -> Strings.SCOPE_APP_PLATFORM
            LsposedScope.SCREEN_RECORDER -> Strings.SCOPE_SCREEN_RECORDER
            LsposedScope.XIAOBU_KEYBOARD -> Strings.SCOPE_XIAOBU_KEYBOARD
            LsposedScope.GALLERY -> Strings.SCOPE_GALLERY
            LsposedScope.PHONE_MANAGER -> Strings.SCOPE_PHONE_MANAGER
            LsposedScope.FILE_MANAGER -> Strings.SCOPE_FILE_MANAGER
            LsposedScope.SCREEN_RECOGNITION -> Strings.SCOPE_SCREEN_RECOGNITION
            LsposedScope.TETHERING -> Strings.SCOPE_TETHERING
        },
    )
