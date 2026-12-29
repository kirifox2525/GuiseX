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
import com.houvven.guise.module.apps.AppInfo
import com.houvven.guise.module.ktx.showToast
import com.houvven.guise.ui.components.AppListSearchOverlay
import com.houvven.guise.ui.components.AppListSettings
import com.houvven.guise.ui.components.InstalledAppCard
import com.houvven.guise.ui.components.InstalledAppList
import com.houvven.guise.ui.components.miuix.GuiseIcons
import com.houvven.guise.ui.components.miuix.GuisePageScaffold
import com.houvven.guise.ui.components.miuix.TopBarButton
import com.houvven.guise.ui.components.miuix.UiSpacing
import com.houvven.guise.ui.routing.LauncherState
import com.houvven.guise.xposed.config.ModuleConfig
import com.houvven.guise.xposed.config.ModuleConfigManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.glass.glassSearchBarTransition
import top.yukonga.miuix.kmp.glass.rememberGlassSearchBarAlpha

@Composable
fun DeployScreen(
    enabledSnapshot: List<String>?,
    onRegroup: () -> Unit,
    searching: Boolean,
    onSearchingChange: (Boolean) -> Unit,
    onOpenConfig: (AppInfo) -> Unit,
) {

    val context = LocalContext.current
    var refreshing by rememberSaveable { mutableStateOf(false) }
    val prioritizedPackages = remember(enabledSnapshot) { enabledSnapshot?.toSet() }
    val listState = rememberLazyListState()
    val resultsState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val searchAlpha = rememberGlassSearchBarAlpha(searching)
    val cancelSearch = { onSearchingChange(false) }
    val onRefresh: () -> Unit = {
        coroutineScope.launch {
            refreshing = true
            try {
                LauncherState.apps.value = withContext(Dispatchers.IO) {
                    com.houvven.guise.module.apps.AppInfoProvider.getList()
                }
                onRegroup()
            } finally {
                refreshing = false
            }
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
            AppListSettings.DEPLOY.OptionsMenu(stringResource(R.string.action_deploy)) {
                onRegroup()
                listState.requestScrollToItem(0)
            }
        }

        LauncherTopBar(
            scrollBehavior = scrollBehavior,
            title = stringResource(R.string.action_deploy),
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
            derivedStateOf {
                val installed = LauncherState.apps.value
                val enabled = prioritizedPackages ?: installed.filter { it.isEnable }.mapTo(hashSetOf()) { it.packageName }
                AppListSettings.DEPLOY.orderedApps(installed, enabled, query)
            }
        }
        InstalledAppList(
            apps = apps,
            modifier = modifier,
            contentPadding = padding,
            state = state,
        ) { appInfo, shape ->
            val restartToApplyMessage = stringResource(
                R.string.restart_app_to_apply_configuration,
                appInfo.label,
            )
            InstalledAppCard(
                shape = shape,
                modifier = Modifier.animateItem(),
                appInfo = appInfo,
                checked = appInfo.isEnable,
                showNavigationArrow = true,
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
