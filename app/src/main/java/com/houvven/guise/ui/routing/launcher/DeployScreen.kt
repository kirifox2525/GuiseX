package com.houvven.guise.ui.routing.launcher

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.houvven.guise.R
import com.houvven.guise.constant.AppConfigKey
import com.houvven.guise.module.apps.AppInfo
import com.houvven.guise.module.apps.AppSortTypes
import com.houvven.guise.module.ktx.showToast
import com.houvven.guise.ui.components.AppListSearchOverlay
import com.houvven.guise.ui.components.InstalledAppCard
import com.houvven.guise.ui.components.InstalledAppList
import com.houvven.guise.ui.components.miuix.GlassActionMenu
import com.houvven.guise.ui.components.miuix.GuiseIcons
import com.houvven.guise.ui.components.miuix.GuisePageScaffold
import com.houvven.guise.ui.components.miuix.TopBarButton
import com.houvven.guise.ui.components.miuix.UiSpacing
import com.houvven.guise.ui.routing.LauncherState
import com.houvven.guise.xposed.config.ModuleConfig
import com.houvven.guise.xposed.config.ModuleConfigManager
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.glass.glassSearchBarTransition
import top.yukonga.miuix.kmp.glass.rememberGlassSearchBarAlpha

private val appSortType by derivedStateOf {
    mutableStateOf(
        AppSortTypes.valueOf(
            AppConfigKey.mmkv.decodeString(
                AppConfigKey.APP_SORT_TYPE,
                AppSortTypes.NAME.name
            ) ?: AppSortTypes.NAME.name
        )
    )
}
private val searchByPackageName by derivedStateOf {
    mutableStateOf(AppConfigKey.run { mmkv.decodeBool(APP_SEARCH_BY_PACKAGE_NAME, false) })
}

private val displaySystemApp by derivedStateOf {
    mutableStateOf(AppConfigKey.run { mmkv.decodeBool(DISPLAY_SYSTEM_APP, false) })
}

private val reverseOrder by derivedStateOf {
    mutableStateOf(AppConfigKey.run { mmkv.decodeBool(APP_REVERSE_SORT, false) })
}

private fun generateApps(prioritizedPackages: Collection<String>, query: String): List<AppInfo> {
    var result = LauncherState.apps.value
    if (!displaySystemApp.value) result = result.filterNot { it.isSystemApp }

    if (query.isNotBlank()) {
        result = result.filter {
            it.label.contains(query, true) ||
                (searchByPackageName.value && it.packageName.contains(query, true))
        }
    }
    result = when (appSortType.value) {
        AppSortTypes.NAME -> result.sortedBy {
            Collator.getInstance(Locale.CHINA).getCollationKey(it.label)
        }

        AppSortTypes.PACKAGE_NAME -> result.sortedBy { it.packageName }
        AppSortTypes.INSTALL_TIME -> result.sortedBy { it.installTime }
        AppSortTypes.UPDATE_TIME -> result.sortedBy { it.updateTime }
    }
    if (reverseOrder.value) result = result.reversed()
    return result.sortedWith { a, b ->
        val aPrioritized = a.packageName in prioritizedPackages
        val bPrioritized = b.packageName in prioritizedPackages
        if (aPrioritized == bPrioritized) 0 else if (aPrioritized) -1 else 1
    }
}

@Composable
fun DeployScreen(
    searching: Boolean,
    onSearchingChange: (Boolean) -> Unit,
    onOpenConfig: (AppInfo) -> Unit,
) {

    val context = LocalContext.current
    var refreshing by rememberSaveable { mutableStateOf(false) }
    var prioritizedPackages by rememberSaveable {
        mutableStateOf(
            LauncherState.apps.value.filter { it.isEnable }.map { it.packageName }
        )
    }
    val listState = rememberLazyListState()
    val resultsState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val searchAlpha = rememberGlassSearchBarAlpha(searching)
    val cancelSearch = { onSearchingChange(false) }
    val onRefresh: () -> Unit = {
        coroutineScope.launch {
            refreshing = true
            val apps = withContext(Dispatchers.IO) {
                com.houvven.guise.module.apps.AppInfoProvider.getList()
            }
            LauncherState.apps.value = apps
            prioritizedPackages = apps.filter { it.isEnable }.map { it.packageName }
            refreshing = false
        }
    }

    val scrollBehavior = MiuixScrollBehavior()
    @Composable
    fun Bar() {
        val actions = @Composable {
            TopBarButton(
                icon = GuiseIcons.Search,
                description = stringResource(android.R.string.search_go),
                onClick = { onSearchingChange(true) },
            )
            fun toggle(label: String, key: String, state: MutableState<Boolean>) =
                DropdownItem(text = label, selected = state.value, onClick = {
                    state.value = !state.value
                    AppConfigKey.mmkv.encode(key, state.value)
                })

            GlassActionMenu(
                icon = GuiseIcons.Options,
                description = stringResource(R.string.action_deploy),
                collapseOnSelection = false,
                items = AppSortTypes.entries.map { sort ->
                    DropdownItem(text = sort.depict, selected = appSortType.value == sort, onClick = {
                        appSortType.value = sort
                        AppConfigKey.mmkv.encode(AppConfigKey.APP_SORT_TYPE, sort.name)
                    })
                },
                secondaryItems = listOf(
                    toggle(stringResource(R.string.also_search_for_package), AppConfigKey.APP_SEARCH_BY_PACKAGE_NAME, searchByPackageName),
                    toggle(stringResource(R.string.display_system_apps), AppConfigKey.DISPLAY_SYSTEM_APP, displaySystemApp),
                    toggle(stringResource(R.string.apps_reverse_order), AppConfigKey.APP_REVERSE_SORT, reverseOrder),
                ),
            )
        }

        LauncherTopBar(
            scrollBehavior = scrollBehavior,
            title = stringResource(R.string.app_name),
            actions = { actions() },
            contentModifier = Modifier.glassSearchBarTransition(searching) { searchAlpha.value },
        )
    }

    @Composable
    fun AppsList(
        query: String,
        state: LazyListState,
        padding: PaddingValues,
        modifier: Modifier = Modifier,
        open: (AppInfo) -> Unit = onOpenConfig,
    ) {
        val apps by remember(query, prioritizedPackages) {
            derivedStateOf { generateApps(prioritizedPackages, query) }
        }
        InstalledAppList(
            apps = apps,
            modifier = modifier,
            contentPadding = padding,
            state = state,
        ) { appInfo ->
            val restartToApplyMessage = stringResource(
                R.string.restart_app_to_apply_configuration,
                appInfo.label,
            )
            InstalledAppCard(
                modifier = Modifier.animateItem(),
                appInfo = appInfo,
                checked = appInfo.isEnable,
                highlightChecked = true,
                onClick = { open(appInfo) },
                onCheckedChange = { enabled ->
                    val manager = ModuleConfigManager.of(
                        ModuleConfig.get(appInfo.packageName)
                    )
                    if (enabled) {
                        manager.setEnabled(true)
                        context.showToast(restartToApplyMessage, Toast.LENGTH_LONG)
                    } else {
                        coroutineScope.launch {
                            val stopResult = manager.stopIfHooked()
                            manager.setEnabled(false)
                            stopResult.fold(
                                onSuccess = {
                                    context.showToast(
                                        restartToApplyMessage,
                                        Toast.LENGTH_LONG,
                                    )
                                },
                                onFailure = {
                                    context.showToast(
                                        "$restartToApplyMessage\n${it.message ?: it}",
                                        Toast.LENGTH_LONG,
                                    )
                                },
                            )
                        }
                    }
                },
            )
        }
    }

    Box(Modifier.fillMaxSize()) {
        GuisePageScaffold(
            isContentScrolled = { listState.canScrollBackward },
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                .then(if (searching) Modifier.clearAndSetSemantics {} else Modifier),
            contentWindowInsets = WindowInsets(0),
            topBar = { Bar() },
        ) { pd ->
            PullToRefresh(
                topAppBarScrollBehavior = scrollBehavior,
                isRefreshing = refreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = searchAlpha.value },
                contentPadding = pd,
            ) {
                AppsList(
                    query = "",
                    state = listState,
                    padding = PaddingValues(
                        top = pd.calculateTopPadding() + 6.dp,
                        bottom = pd.calculateBottomPadding() + UiSpacing.Gap + LocalDockPadding.current,
                    ),
                )
            }
            LaunchedEffect(Unit) {
                // Present the first frame before package-manager calls and icon rasterization.
                withFrameNanos { }
                if (LauncherState.apps.value.isEmpty()) onRefresh()
            }
        }
        AppListSearchOverlay(
            expanded = searching,
            onDismiss = cancelSearch,
            scrollOffset = {
                when {
                    resultsState.layoutInfo.totalItemsCount == 0 -> 0f
                    resultsState.firstVisibleItemIndex > 0 -> Float.MAX_VALUE
                    else -> resultsState.firstVisibleItemScrollOffset.toFloat()
                }
            },
        ) { query, padding ->
            LaunchedEffect(query) { if (searching) resultsState.scrollToItem(0) }
            AppsList(
                query = query,
                state = resultsState,
                padding = padding,
                modifier = Modifier.navigationBarsPadding(),
                open = {
                    cancelSearch()
                    onOpenConfig(it)
                },
            )
        }
    }
}
