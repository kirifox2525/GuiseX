package com.houvven.guise.ui.routing.launcher

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.houvven.guise.R
import com.houvven.guise.constant.AppConfigKey
import com.houvven.guise.module.apps.AppInfo
import com.houvven.guise.module.apps.AppSortTypes
import com.houvven.guise.module.ktx.showToast
import com.houvven.guise.ui.components.AppIcon
import com.houvven.guise.ui.components.miuix.CheckOption
import com.houvven.guise.ui.components.simplify.NoBtnAlertDialog
import com.houvven.guise.ui.components.simplify.SimplifyIcon
import com.houvven.guise.ui.routing.LauncherState
import com.houvven.guise.xposed.config.ModuleConfig
import com.houvven.guise.xposed.config.ModuleConfigManager
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
private fun AppCard(
    modifier: Modifier,
    appInfo: AppInfo,
    onOpenConfig: (AppInfo) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
) {
    Card(
        modifier = modifier.padding(horizontal = 16.dp).fillMaxWidth(),
        onClick = { onOpenConfig(appInfo) },
        colors = CardDefaults.defaultColors(
            color = if (appInfo.isEnable) MiuixTheme.colorScheme.primaryContainer
                    else MiuixTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val iconModifier = Modifier
                .padding(horizontal = 8.dp)
                .size(36.dp)
            AppIcon(appInfo.packageName, iconModifier)
            val typography = MiuixTheme.textStyles
            Column(Modifier.weight(1f)) {
                val appType = stringResource(
                    if (appInfo.isSystemApp) R.string.app_type_system else R.string.app_type_user
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = appInfo.label,
                        modifier = Modifier.weight(1f),
                        style = typography.body1,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = appType,
                        modifier = Modifier.padding(start = 6.dp, end = 4.dp),
                        style = typography.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.45f),
                        maxLines = 1,
                    )
                }
                Text(
                    text = appInfo.packageName,
                    style = typography.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            CheckOption(
                checked = appInfo.isEnable,
                onCheckedChange = onEnabledChange,
            )
        }
    }
}

@Composable
fun DeployScreen(onOpenConfig: (AppInfo) -> Unit) {

    val context = LocalContext.current
    var displayMenu by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var refreshing by rememberSaveable { mutableStateOf(false) }
    var prioritizedPackages by rememberSaveable {
        mutableStateOf(
            LauncherState.apps.value.filter { it.isEnable }.map { it.packageName }
        )
    }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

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

    val cancelSearch = { searching = false; query = "" }

    val scrollBehavior = MiuixScrollBehavior()
    @Composable
    fun Bar() {
        val focusRequester = remember { FocusRequester() }
        // val focusManager = LocalFocusManager.current
        val searchField = @Composable {
            androidx.compose.animation.AnimatedVisibility(visible = searching) {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    label = stringResource(R.string.search_placeholder),
                    useLabelAsPlaceholder = true,
                    leadingIcon = { SimplifyIcon(Icons.Default.Search) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .focusRequester(focusRequester),
                    textStyle = MiuixTheme.textStyles.body1
                )
                // 将焦点移动到搜索框
                LaunchedEffect(searching) {
                    if (!searching) return@LaunchedEffect
                    focusRequester.requestFocus()
                    // focusManager.moveFocus(FocusDirection.Down)
                }
            }
        }
        val actions = @Composable {
            if (searching.not()) IconButton(onClick = { searching = true }) {
                SimplifyIcon(Icons.Default.Search)
            } else IconButton(onClick = cancelSearch) {
                SimplifyIcon(Icons.Default.Close)
            }
            IconButton(onClick = { displayMenu = true }) { SimplifyIcon(Icons.Default.Menu) }
        }

        LauncherTopBar(
            scrollBehavior = scrollBehavior,
            title = if (searching) "" else stringResource(R.string.app_name),
            actions = { actions() },
            expandable = !searching,
            bottomContent = searchField,
        )
    }

    @Composable
    fun Menu() {
        val modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))

        @Composable
        fun RadioItem(text: String, value: AppSortTypes, state: MutableState<AppSortTypes>) {
            Row(
                modifier = modifier.clickable(onClick = { state.value = value }).padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = value == state.value, onClick = { state.value = value })
                Text(text, style = MiuixTheme.textStyles.body2)
            }
        }

        @Composable
        fun CheckboxItem(text: String, state: MutableState<Boolean>) {
            Row(
                modifier = modifier.clickable(onClick = { state.value = !state.value }).padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CheckOption(checked = state.value, onCheckedChange = { state.value = it })
                Text(text, style = MiuixTheme.textStyles.body2)
            }
        }

        NoBtnAlertDialog(onDismissRequest = {
            displayMenu = false
            AppConfigKey.mmkv.run {
                /* putBoolean(AppConfigKey.APP_REVERSE_SORT, reverseOrder.value)
                putBoolean(AppConfigKey.DISPLAY_SYSTEM_APP, displaySystemApp.value)
                putBoolean(AppConfigKey.APP_SEARCH_BY_PACKAGE_NAME, searchByPackageName.value)
                putString(AppConfigKey.APP_SORT_TYPE, appSortType.value.name) */
                encode(AppConfigKey.APP_SORT_TYPE, appSortType.value.name)
                encode(AppConfigKey.APP_SEARCH_BY_PACKAGE_NAME, searchByPackageName.value)
                encode(AppConfigKey.DISPLAY_SYSTEM_APP, displaySystemApp.value)
                encode(AppConfigKey.APP_REVERSE_SORT, reverseOrder.value)
            }

        }) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                AppSortTypes.values().forEach { RadioItem(it.depict, it, appSortType) }
                HorizontalDivider(Modifier.padding(vertical = 10.dp))
                CheckboxItem(
                    text = stringResource(R.string.also_search_for_package),
                    state = searchByPackageName
                )
                CheckboxItem(
                    text = stringResource(R.string.display_system_apps),
                    state = displaySystemApp
                )
                CheckboxItem(
                    text = stringResource(R.string.apps_reverse_order),
                    state = reverseOrder
                )
            }
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = { Bar() }
    ) { pd ->
        PullToRefresh(
            topAppBarScrollBehavior = scrollBehavior,
            isRefreshing = refreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .padding(top = pd.calculateTopPadding(), bottom = pd.calculateBottomPadding())
                .fillMaxSize(),
        ) {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    items = generateApps(prioritizedPackages, query),
                    key = { appInfo -> appInfo.packageName },
                ) { appInfo ->
                    val restartToApplyMessage = stringResource(
                        R.string.restart_app_to_apply_configuration,
                        appInfo.label,
                    )
                    AppCard(
                        modifier = Modifier.animateItem(),
                        appInfo = appInfo,
                        onOpenConfig = onOpenConfig,
                        onEnabledChange = { enabled ->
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
        }
        LaunchedEffect(Unit) {
            // Let Compose present the first frame before package-manager Binder calls,
            // label decoding and icon rasterization begin.
            withFrameNanos { }
            if (LauncherState.apps.value.isEmpty()) onRefresh()
        }
        if (displayMenu) Menu()
    }

    BackHandler(
        enabled = searching,
        onBack = cancelSearch
    )
}
