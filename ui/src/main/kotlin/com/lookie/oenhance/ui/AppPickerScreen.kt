package com.lookie.oenhance.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserManager
import android.provider.Settings
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lookie.oenhance.contract.AppPickerNameOrder
import com.lookie.oenhance.contract.AppSelection
import com.lookie.oenhance.contract.AppSelectionKey
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.Strings
import com.lookie.oenhance.designsystem.AppGlyph
import com.lookie.oenhance.designsystem.imageVector
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.TagView
import io.github.suqi8.coui.kmp.basic.TagViewDefaults
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.Checkbox
import io.github.suqi8.coui.kmp.basic.DropdownDefaults
import io.github.suqi8.coui.kmp.basic.DropdownEntry
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.EmptyState
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.InfiniteProgressIndicator
import io.github.suqi8.coui.kmp.basic.PullToRefresh
import io.github.suqi8.coui.kmp.basic.TopAppBarSearchBar
import io.github.suqi8.coui.kmp.basic.rememberTopAppBarSearchState
import io.github.suqi8.coui.kmp.basic.topAppBarSearchContent
import io.github.suqi8.coui.kmp.basic.topAppBarSearchResults
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.basic.More
import io.github.suqi8.coui.kmp.popup.OverlayDropdownPopup
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.utils.COUILayoutGrid
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

private data class AppPickerItem(
    val selection: AppSelection,
    val label: String,
    val summary: String,
    val info: android.content.pm.ApplicationInfo,
    val isSystemApp: Boolean,
    val sortKey: String,
    val tag: String? = null,
)

private data class AppPickerSection(
    val key: String,
    val title: String,
    val items: List<AppPickerItem>,
)

@Composable
fun AppPickerScreen(
    title: String,
    selectionKey: AppSelectionKey,
    selected: Set<AppSelection>,
    onSelectedChange: (Set<AppSelection>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val loader = remember(context) { AppPickerLoader(context.applicationContext) }
    var canReadAppList by remember { mutableStateOf(hasAppListPermission(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    canReadAppList = hasAppListPermission(context)
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val readAppListPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            canReadAppList = granted || hasAppListPermission(context)
        }
    val appDetailsLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            canReadAppList = hasAppListPermission(context)
        }
    var allApps by remember { mutableStateOf(emptyList<AppPickerItem>()) }
    var hasLoaded by remember { mutableStateOf(false) }
    var selectedSnapshot by remember { mutableStateOf(selected) }
    var pinnedSelection by remember { mutableStateOf(selected) }
    var showSystemApps by remember {
        mutableStateOf(selectionKey == AppSelectionKey.HIDE_DESKTOP_APPS)
    }
    var menuExpanded by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val searchState = rememberTopAppBarSearchState(active = searching)
    val pageListState = rememberLazyListState()
    val resultsListState = rememberLazyListState()
    val scrollBehavior = COUIScrollBehavior()
    val latestSelected by rememberUpdatedState(selected)

    LaunchedEffect(Unit) {
        if (!canReadAppList) {
            readAppListPermissionLauncher.launch(READ_APPS_PERMISSION)
        }
    }
    LaunchedEffect(loader, selectionKey, refreshKey, canReadAppList) {
        if (!canReadAppList) return@LaunchedEffect
        try {
            val loaded =
                withContext(Dispatchers.IO) {
                    loader.load(
                        launchableOnly = selectionKey == AppSelectionKey.HIDE_DESKTOP_APPS,
                    )
                }
            val snapshot = latestSelected
            allApps = loaded
            selectedSnapshot = snapshot
            pinnedSelection = snapshot
        } finally {
            hasLoaded = true
            isRefreshing = false
        }
    }
    LaunchedEffect(selected) {
        if (selected != selectedSnapshot) {
            selectedSnapshot = selected
        }
    }

    val sections =
        remember(allApps, showSystemApps, selectedSnapshot, pinnedSelection, I18n.currentLanguage) {
            buildSections(
                apps = allApps,
                showSystemApps = showSystemApps,
                selected = selectedSnapshot,
                pinned = pinnedSelection,
            )
        }
    val matchedApps =
        remember(allApps, query) {
            val needle = query.trim()
            if (needle.isEmpty()) {
                allApps
            } else {
                val compact = needle.replace(" ", "").lowercase()
                allApps.filter { item ->
                    item.label.contains(needle, ignoreCase = true) ||
                        item.summary.contains(needle, ignoreCase = true) ||
                        item.sortKey.contains(compact)
                }
            }
        }
    val resultSections =
        remember(
            matchedApps,
            sections,
            showSystemApps,
            selectedSnapshot,
            pinnedSelection,
            I18n.currentLanguage,
        ) {
            if (matchedApps === allApps) {
                sections
            } else {
                buildSections(
                    apps = matchedApps,
                    showSystemApps = showSystemApps,
                    selected = selectedSnapshot,
                    pinned = pinnedSelection,
                )
            }
        }
    val selectedCount =
        remember(allApps, selectedSnapshot) {
            allApps.count { item -> item.selection in selectedSnapshot }
        }
    val onSelectionChange: (Set<AppSelection>) -> Unit = { updated ->
        selectedSnapshot = updated
        onSelectedChange(updated)
    }

    OEnhancePageScaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { material ->
            OEnhanceTopAppBar(
                title = title,
                subtitle =
                    I18n.format(
                        Strings.UI_APP_PICKER_SELECTED_SUMMARY,
                        "count" to selectedCount.toString(),
                    ),
                hideSubtitleOnCollapse = true,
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
                        label = I18n.get(Strings.UI_APP_PICKER_SEARCH_HINT),
                    )
                },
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
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            material = true,
                        ) {
                            Icon(
                                imageVector = COUIIcons.Basic.More,
                                contentDescription = I18n.get(Strings.UI_MORE_OPTIONS),
                            )
                        }
                        OverlayDropdownPopup(
                            entry =
                                DropdownEntry(
                                    items =
                                        listOf(
                                            DropdownItem(
                                                text =
                                                    I18n.get(
                                                        Strings.UI_APP_PICKER_SHOW_SYSTEM_APPS,
                                                    ),
                                                selected = showSystemApps,
                                                onClick = {
                                                    showSystemApps = !showSystemApps
                                                },
                                            ),
                                        ),
                                ),
                            show = menuExpanded,
                            onDismiss = { menuExpanded = false },
                            onDismissFinished = { menuExpanded = false },
                            maxHeight = null,
                            dropdownColors = DropdownDefaults.dropdownColors(),
                            renderInRootScaffold = true,
                            collapseOnSelection = true,
                        )
                    }
                },
            )
        },
    ) { paddingValues, _ ->
        if (!canReadAppList) {
            EmptyState(
                title = I18n.get(Strings.UI_APP_PICKER_PERMISSION_TITLE),
                subtitle = I18n.get(Strings.UI_APP_PICKER_PERMISSION_SUMMARY),
                actionText = I18n.get(Strings.UI_APP_PICKER_PERMISSION_ACTION),
                onActionClick = {
                    appDetailsLauncher.launch(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        },
                    )
                },
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
            )
            return@OEnhancePageScaffold
        }
        if (!hasLoaded) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                InfiniteProgressIndicator()
            }
            return@OEnhancePageScaffold
        }
        PullToRefresh(
            isRefreshing = isRefreshing,
            onRefresh = {
                if (!isRefreshing) {
                    isRefreshing = true
                    refreshKey++
                }
            },
            modifier = Modifier.fillMaxSize(),
            contentPadding = paddingValues,
            topAppBarScrollBehavior = scrollBehavior,
            refreshTexts = pullRefreshTexts(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (searchState.isContentVisible) {
                    LazyColumn(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .scrollEndHaptic()
                                .overScrollVertical()
                                .nestedScroll(scrollBehavior.nestedScrollConnection)
                                .topAppBarSearchContent(searchState),
                        state = pageListState,
                        contentPadding = paddingValues,
                        flingBehavior = rememberCOUIFlingBehavior(),
                    ) {
                        if (sections.isEmpty()) {
                            item(key = "empty") {
                                EmptyState(
                                    title = I18n.get(Strings.UI_APP_PICKER_EMPTY),
                                    modifier = Modifier.fillParentMaxSize(),
                                )
                            }
                        } else {
                            items(
                                items = sections,
                                key = { section -> "page:${section.key}" },
                            ) { section ->
                                AppPickerSectionCard(
                                    section = section,
                                    loader = loader,
                                    selectedSnapshot = selectedSnapshot,
                                    onSelectionChange = onSelectionChange,
                                )
                            }
                        }
                    }
                }
                if (searchState.isResultsVisible) {
                    LazyColumn(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .scrollEndHaptic()
                                .overScrollVertical()
                                .nestedScroll(scrollBehavior.nestedScrollConnection)
                                .topAppBarSearchResults(searchState),
                        state = resultsListState,
                        contentPadding = paddingValues,
                        flingBehavior = rememberCOUIFlingBehavior(),
                    ) {
                        if (resultSections.isEmpty()) {
                            item(key = "empty_results") {
                                EmptyState(
                                    title = I18n.get(Strings.UI_SEARCH_EMPTY),
                                    modifier = Modifier.fillParentMaxSize(),
                                )
                            }
                        } else {
                            items(
                                items = resultSections,
                                key = { section -> "result:${section.key}" },
                            ) { section ->
                                AppPickerSectionCard(
                                    section = section,
                                    loader = loader,
                                    selectedSnapshot = selectedSnapshot,
                                    onSelectionChange = onSelectionChange,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildSections(
    apps: List<AppPickerItem>,
    showSystemApps: Boolean,
    selected: Set<AppSelection>,
    pinned: Set<AppSelection>,
): List<AppPickerSection> {
    val visible =
        apps.filter { item ->
            showSystemApps ||
                !item.isSystemApp ||
                item.selection in selected ||
                item.selection in pinned
        }
    val picked = visible.filter { it.selection in pinned }
    val remaining = visible.filter { it.selection !in pinned }
    return buildList {
        if (picked.isNotEmpty()) {
            add(
                AppPickerSection(
                    key = "selected",
                    title = I18n.get(Strings.UI_APP_PICKER_SELECTED_SECTION),
                    items = picked,
                ),
            )
        }
        remaining
            .groupBy { AppPickerNameOrder.sectionKey(it.sortKey) }
            .forEach { (key, items) ->
                add(AppPickerSection(key = key, title = key, items = items))
            }
    }
}

@Composable
private fun AppPickerSectionCard(
    section: AppPickerSection,
    loader: AppPickerLoader,
    selectedSnapshot: Set<AppSelection>,
    onSelectionChange: (Set<AppSelection>) -> Unit,
) {
    PreferenceCategory(title = section.title)
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = COUILayoutGrid.CardMarginHorizontal)
                .padding(bottom = COUILayoutGrid.CardMarginHorizontal),
    ) {
        CardListGroup {
            section.items.forEach { item ->
                item(key = item.selection.key) {
                    AppPickerRow(
                        item = item,
                        loader = loader,
                        checked = item.selection in selectedSnapshot,
                        onToggle = {
                            val updated =
                                if (item.selection in selectedSnapshot) {
                                    selectedSnapshot - item.selection
                                } else {
                                    selectedSnapshot + item.selection
                                }
                            onSelectionChange(updated)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AppPickerRow(
    item: AppPickerItem,
    loader: AppPickerLoader,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val icon by
        produceState<ImageBitmap?>(
            initialValue = loader.cachedIcon(item.selection.key),
            key1 = item.selection.key,
        ) {
            if (value == null) {
                value = withContext(Dispatchers.IO) { loader.loadIcon(item) }
            }
        }
    BasicComponent(
        startAction = {
            val currentIcon = icon
            if (currentIcon != null) {
                Icon(
                    bitmap = currentIcon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = Color.Unspecified,
                )
            } else {
                Icon(
                    imageVector = AppGlyph.ICON_STYLE.imageVector(),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
        endActions = {
            Checkbox(
                state = if (checked) ToggleableState.On else ToggleableState.Off,
                onClick = null,
            )
        },
        onClick = onToggle,
        role = Role.Checkbox,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = item.label,
                style = COUITheme.textStyles.headlineXS,
                color = COUITheme.colorScheme.labelPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            item.tag?.let { tag ->
                TagView(
                    text = tag,
                    modifier = Modifier.padding(start = 6.dp),
                    colors = TagViewDefaults.tagViewColors(),
                )
            }
        }
        Text(
            text = item.summary,
            style = COUITheme.textStyles.bodyS,
            color = COUITheme.colorScheme.labelSecondary,
        )
    }
}

private const val READ_APPS_PERMISSION = "com.android.permission.GET_INSTALLED_APPS"

private fun hasAppListPermission(context: Context): Boolean {
    val hasOplusPermission =
        runCatching { context.packageManager.getPermissionInfo(READ_APPS_PERMISSION, 0) }.isSuccess
    return if (hasOplusPermission) {
        context.checkSelfPermission(READ_APPS_PERMISSION) == PackageManager.PERMISSION_GRANTED
    } else {
        context.checkSelfPermission(Manifest.permission.QUERY_ALL_PACKAGES) ==
            PackageManager.PERMISSION_GRANTED
    }
}

private class AppPickerLoader(
    private val context: Context,
) {
    private val packageManager = context.packageManager
    private val primaryUserId = Process.myUid() / 100_000
    private val iconCache = LruCache<String, ImageBitmap>(ICON_CACHE_SIZE)
    private val iconSemaphore = Semaphore(ICON_DECODE_PERMITS)
    private val romanizer: (String) -> String? by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        appNameRomanizer
    }
    private val alternateUserIds: List<Int> by lazy(LazyThreadSafetyMode.NONE) {
        discoverAlternateUserIds()
    }

    fun load(launchableOnly: Boolean = false): List<AppPickerItem> {
        val installed = queryPrimaryApps(launchableOnly = launchableOnly)
        val launchablePackages =
            if (launchableOnly) {
                installed.mapTo(HashSet()) { info -> info.packageName }
            } else {
                null
            }
        val result = ArrayList<AppPickerItem>(installed.size + alternateUserIds.size * 8)
        installed.mapTo(result) { info ->
            toItem(
                info = info,
                userId = primaryUserId,
                isCloned = false,
                cloneSlot = 0,
            )
        }
        alternateUserIds.forEachIndexed { index, userId ->
            runCatching { queryLaunchableAppsAsUser(userId, launchablePackages) }
                .getOrDefault(emptyList())
                .mapTo(result) { info ->
                    toItem(
                        info = info,
                        userId = userId,
                        isCloned = true,
                        cloneSlot = index + 1,
                    )
                }
        }
        OEnhanceLog.i(
            "通用应用选择页加载：主用户=${installed.size}，分身用户=${alternateUserIds.size}，" +
                "仅桌面图标=$launchableOnly，总计=${result.size}",
        )
        val order =
            AppPickerNameOrder.comparator<AppPickerItem>(
                sortKey = { it.sortKey },
                label = { it.label },
                tieBreak = { it.selection.key },
            )
        return result.distinctBy { it.selection.key }.sortedWith(order)
    }

    private fun queryPrimaryApps(
        launchableOnly: Boolean,
    ): List<android.content.pm.ApplicationInfo> {
        if (!launchableOnly) {
            return runCatching { packageManager.getInstalledApplications(0) }
                .getOrDefault(emptyList())
        }
        return runCatching {
                val intent =
                    Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_LAUNCHER)
                packageManager.queryIntentActivities(intent, 0)
                    .mapNotNull { resolveInfo ->
                        resolveInfo.activityInfo?.applicationInfo
                    }
                    .distinctBy { info -> info.packageName }
            }.onFailure { error ->
                OEnhanceLog.w("查询有桌面图标的应用失败", error)
            }.getOrDefault(emptyList())
    }

    fun cachedIcon(key: String): ImageBitmap? = iconCache.get(key)

    suspend fun loadIcon(item: AppPickerItem): ImageBitmap? {
        iconCache.get(item.selection.key)?.let { return it }
        return iconSemaphore.withPermit {
            iconCache.get(item.selection.key)?.let { return@withPermit it }
            runCatching { item.info.loadIcon(packageManager).toImageBitmap() }
                .getOrNull()
                ?.also { bitmap -> iconCache.put(item.selection.key, bitmap) }
        }
    }

    private fun toItem(
        info: android.content.pm.ApplicationInfo,
        userId: Int,
        isCloned: Boolean,
        cloneSlot: Int,
    ): AppPickerItem {
        val label =
            runCatching { info.loadLabel(packageManager).toString() }
                .getOrNull()
                ?.takeIf { value -> value.isNotBlank() }
                ?: info.packageName
        val displayLabel = label
        val isSystemApp =
            info.flags and
                (
                    android.content.pm.ApplicationInfo.FLAG_SYSTEM or
                        android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
                ) != 0
        val summary =
            if (isCloned) {
                "${info.packageName}@$userId"
            } else {
                info.packageName
            }
        return AppPickerItem(
            selection = AppSelection(info.packageName, userId),
            label = displayLabel,
            summary = summary,
            info = info,
            isSystemApp = isSystemApp,
            sortKey = AppPickerNameOrder.sortKey(displayLabel, romanizer),
            tag = if (isCloned) I18n.get(Strings.UI_APP_PICKER_CLONE_TAG) else null,
        )
    }

    private fun discoverAlternateUserIds(): List<Int> {
        val userManager =
            context.getSystemService(Context.USER_SERVICE) as? UserManager
                ?: return emptyList()
        val ids = LinkedHashSet<Int>()
        runCatching {
            userManager.userProfiles.forEach { handle ->
                val identifier =
                    runCatching {
                        handle.javaClass.getMethod("getIdentifier").invoke(handle) as? Int
                    }.getOrNull()
                identifier?.let(ids::add)
            }
        }.onFailure { error -> OEnhanceLog.w("读取用户资料列表失败", error) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            runCatching {
                val getUsers = UserManager::class.java.getDeclaredMethod("getUsers")
                @Suppress("UNCHECKED_CAST")
                val users = (getUsers.invoke(userManager) as? List<*>).orEmpty()
                users.forEach { raw ->
                    val info = raw ?: return@forEach
                    val clone =
                        runCatching {
                            info.javaClass.getMethod("isCloneProfile").invoke(info) as? Boolean
                        }.getOrNull()
                    if (clone == true) {
                        runCatching { info.javaClass.getMethod("getId").invoke(info) as? Int }
                            .getOrNull()
                            ?.let(ids::add)
                    }
                }
            }.onFailure { error -> OEnhanceLog.w("读取全部用户失败", error) }
        }
        val result = ids.filter { userId -> userId != primaryUserId }.sortedDescending()
        OEnhanceLog.i("发现分身/多用户：$result")
        return result
    }

    private fun queryLaunchableAppsAsUser(
        userId: Int,
        allowedPackages: Set<String>? = null,
    ): List<android.content.pm.ApplicationInfo> {
        val binder =
            runCatching {
                    Class.forName("android.app.ActivityThread")
                        .getMethod("getPackageManager")
                        .invoke(null)
                }.getOrNull()
        if (binder == null) {
            OEnhanceLog.w("分身应用查询失败：取不到 IPackageManager (user=$userId)")
            return emptyList()
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val intType = Int::class.javaPrimitiveType!!
        val attempts =
            buildList {
                exactMethod(
                    binder.javaClass,
                    "queryIntentActivities",
                    Intent::class.java,
                    String::class.java,
                    java.lang.Long.TYPE,
                    intType,
                )?.let { method -> add(method to 0L as Any) }
                exactMethod(
                    binder.javaClass,
                    "queryIntentActivities",
                    Intent::class.java,
                    String::class.java,
                    intType,
                    intType,
                )?.let { method -> add(method to 0 as Any) }
            }
        for ((method, flags) in attempts) {
            val raw =
                runCatching { method.invoke(binder, intent, null, flags, userId) }.getOrNull()
            if (raw == null) continue
            val resolved =
                if (raw is List<*>) {
                    raw
                } else {
                    runCatching { raw.javaClass.getMethod("getList").invoke(raw) as? List<*> }
                        .getOrNull()
                        .orEmpty()
                }
            val apps =
                resolved
                    .mapNotNull { it as? android.content.pm.ResolveInfo }
                    .mapNotNull { it.activityInfo?.applicationInfo }
                    .distinctBy { it.packageName }
                    .filter { info ->
                        allowedPackages == null || info.packageName in allowedPackages
                    }
            if (apps.isNotEmpty()) {
                OEnhanceLog.i("分身应用查询：user=$userId，数量=${apps.size}")
                return apps
            }
        }
        val shellPackages = queryPackageNamesByShell(userId)
        if (shellPackages.isNotEmpty()) {
            val primaryApps =
                runCatching { packageManager.getInstalledApplications(0) }
                    .getOrDefault(emptyList())
                    .associateBy { it.packageName }
            val apps =
                shellPackages
                    .mapNotNull { packageName ->
                        primaryApps[packageName]
                            ?: runCatching { packageManager.getApplicationInfo(packageName, 0) }
                                .getOrNull()
                    }
                    .distinctBy { it.packageName }
                    .filter { info ->
                        allowedPackages == null || info.packageName in allowedPackages
                    }
            if (apps.isNotEmpty()) {
                OEnhanceLog.i("分身应用查询（pm）：user=$userId，数量=${apps.size}")
                return apps
            }
        }
        OEnhanceLog.w("分身应用查询失败：user=$userId")
        return emptyList()
    }

    private fun queryPackageNamesByShell(userId: Int): List<String> {
        val output =
            runCatching {
                    val process =
                        ProcessBuilder("sh", "-c", "pm list packages --user $userId")
                            .redirectErrorStream(true)
                            .start()
                    val text = process.inputStream.bufferedReader().use { it.readText() }
                    process.waitFor()
                    text
                }.getOrNull()
                ?: return emptyList()
        return output
            .lineSequence()
            .map { line -> line.trim() }
            .filter { line -> line.startsWith("package:") }
            .map { line -> line.removePrefix("package:").trim() }
            .filter { name -> name.isNotEmpty() }
            .toList()
    }

    private fun exactMethod(
        owner: Class<*>,
        name: String,
        vararg params: Class<*>,
    ): java.lang.reflect.Method? =
        owner.declaredMethods.firstOrNull { candidate ->
            candidate.name == name && candidate.parameterTypes.contentEquals(params)
        }
}

private fun Drawable.toImageBitmap(): ImageBitmap {
    val size = APP_PICKER_ICON_SIZE_PX
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, size, size)
    draw(canvas)
    return bitmap.asImageBitmap()
}

private const val APP_PICKER_ICON_SIZE_PX = 96

private const val ICON_CACHE_SIZE = 160

private const val ICON_DECODE_PERMITS = 4
