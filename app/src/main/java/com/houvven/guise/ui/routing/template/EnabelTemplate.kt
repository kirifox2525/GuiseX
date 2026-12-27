package com.houvven.guise.ui.routing.template

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.houvven.guise.R
import com.houvven.guise.db.Template
import com.houvven.guise.module.apps.AppInfo
import com.houvven.guise.module.apps.AppInfoProvider
import com.houvven.guise.ui.components.AppListSearchOverlay
import com.houvven.guise.ui.components.InstalledAppCard
import com.houvven.guise.ui.components.InstalledAppList
import com.houvven.guise.ui.components.miuix.ActionButton
import com.houvven.guise.ui.components.miuix.GlassActionMenu
import com.houvven.guise.ui.components.miuix.GuiseDialog
import com.houvven.guise.ui.components.miuix.GuiseIcons
import com.houvven.guise.ui.components.miuix.GuisePageScaffold
import com.houvven.guise.ui.components.miuix.GuiseTopBar
import com.houvven.guise.ui.components.miuix.TopBarButton
import com.houvven.guise.ui.components.miuix.UiSpacing
import com.houvven.guise.ui.routing.LauncherState
import com.houvven.guise.ui.routing.LocalNavigator
import com.houvven.guise.xposed.config.ModuleConfig
import com.houvven.guise.xposed.config.ModuleConfigManager
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.glassSearchBarTransition
import top.yukonga.miuix.kmp.glass.rememberGlassSearchBarAlpha

private data class TemplateSelectionSnapshot(
    val apps: List<AppInfo>,
    val selectedPackages: Set<String>,
    val configsByPackage: Map<String, ModuleConfig>,
    val templateNamesBySignature: Map<String, String>,
)

@Composable
fun EnableTemplateScreen(template: Template) {
    val navigator = LocalNavigator.current

    val templateConfig = remember(template.configuration) {
        ModuleConfig.fromJson(template.configuration)
    }

    val availableTemplates = LauncherState.templates.value
    var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var refreshing by remember { mutableStateOf(true) }
    var selectionLoaded by remember { mutableStateOf(false) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var displaySystemApps by rememberSaveable { mutableStateOf(false) }
    var searchByPackageName by rememberSaveable { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    var initiallySelected by remember(template.configuration) {
        mutableStateOf<Set<String>>(emptySet())
    }
    val selects = remember(template.configuration) { mutableStateMapOf<String, Unit>() }
    val approvedReplacements = remember(template.configuration) {
        mutableStateMapOf<String, Unit>()
    }
    var configsByPackage by remember(template.configuration) {
        mutableStateOf<Map<String, ModuleConfig>>(emptyMap())
    }
    var templateNamesBySignature by remember(template.configuration) {
        mutableStateOf<Map<String, String>>(emptyMap())
    }
    var pendingReplacement by remember(template.configuration) {
        mutableStateOf<AppInfo?>(null)
    }
    var prioritizedPackages by remember(template.configuration) {
        mutableStateOf<Set<String>>(emptySet())
    }
    var changesApplied by remember(template.configuration) { mutableStateOf(false) }

    suspend fun loadInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val collator = Collator.getInstance(Locale.CHINA)
        AppInfoProvider.getList().sortedBy { collator.getCollationKey(it.label) }
    }

    fun refreshInstalledApps() {
        if (refreshing) return
        coroutineScope.launch {
            refreshing = true
            try {
                apps = loadInstalledApps()
                LauncherState.apps.value = apps
                prioritizedPackages = selects.keys.toSet()
            } finally {
                refreshing = false
            }
        }
    }

    LaunchedEffect(template.configuration) {
        val snapshot = withContext(Dispatchers.IO) {
            val sortedApps = loadInstalledApps()
            val templateSignature = templateConfig.parameterSignature()
            val configs = ModuleConfig.getAllSaved()
            val configuredPackages = configs
                .asSequence()
                .filter { it.enabled && it.parameterSignature() == templateSignature }
                .mapTo(mutableSetOf()) { it.packageName }
            val selectedPackages = sortedApps
                .asSequence()
                .map { it.packageName }
                .filterTo(mutableSetOf()) { it in configuredPackages }
            TemplateSelectionSnapshot(
                apps = sortedApps,
                selectedPackages = selectedPackages,
                configsByPackage = configs.associateBy { it.packageName },
                templateNamesBySignature = availableTemplates.associate {
                    ModuleConfig.fromJson(it.configuration).parameterSignature() to it.name
                },
            )
        }
        apps = snapshot.apps
        LauncherState.apps.value = snapshot.apps
        initiallySelected = snapshot.selectedPackages
        configsByPackage = snapshot.configsByPackage
        templateNamesBySignature = snapshot.templateNamesBySignature
        selects.clear()
        snapshot.selectedPackages.forEach { selects[it] = Unit }
        prioritizedPackages = snapshot.selectedPackages
        selectionLoaded = true
        refreshing = false
    }

    fun applySelectionChanges() {
        if (changesApplied || !selectionLoaded) return
        changesApplied = true

        ModuleConfigManager.applyTemplateSelection(
            templateConfig = templateConfig,
            initiallySelected = initiallySelected,
            selectedNow = selects.keys.toSet(),
            notifyOnScopeError = false,
        )
    }

    fun matchingApps(query: String): List<AppInfo> {
        var result = if (displaySystemApps) apps else apps.filterNot(AppInfo::isSystemApp)
        if (query.isNotBlank()) {
            result = result.filter { appInfo ->
                appInfo.label.contains(query, ignoreCase = true) ||
                    searchByPackageName && appInfo.packageName.contains(query, ignoreCase = true)
            }
        }
        val (prioritized, remaining) = result.partition { it.packageName in prioritizedPackages }
        return prioritized + remaining
    }

    fun toggleSelection(appInfo: AppInfo) {
        val selected = selects.containsKey(appInfo.packageName)
        if (selected) {
            selects.remove(appInfo.packageName)
        } else {
            val existingConfig = configsByPackage[appInfo.packageName]
            val replacesExistingConfiguration = existingConfig?.enabled == true &&
                !existingConfig.hasSameParameters(templateConfig)
            if (
                replacesExistingConfiguration &&
                !approvedReplacements.containsKey(appInfo.packageName)
            ) {
                pendingReplacement = appInfo
            } else {
                selects[appInfo.packageName] = Unit
            }
        }
    }

    @Composable
    fun AppRows(
        query: String,
        state: LazyListState,
        contentPadding: PaddingValues,
        modifier: Modifier = Modifier,
    ) {
        val filteredApps by remember(query) { derivedStateOf { matchingApps(query) } }
        InstalledAppList(
            apps = filteredApps,
            state = state,
            contentPadding = contentPadding,
            modifier = modifier,
        ) { appInfo ->
            InstalledAppCard(
                appInfo = appInfo,
                checked = selects.containsKey(appInfo.packageName),
                onClick = { toggleSelection(appInfo) },
                onCheckedChange = { toggleSelection(appInfo) },
                modifier = Modifier.animateItem(),
            )
        }
    }

    val listState = rememberLazyListState()
    val resultsState = rememberLazyListState()
    val searchAlpha = rememberGlassSearchBarAlpha(searching)
    Box(Modifier.fillMaxSize()) {
        GuisePageScaffold(
            modifier = if (searching) Modifier.clearAndSetSemantics {} else Modifier,
            isContentScrolled = { listState.canScrollBackward },
            topBar = {
                GuiseTopBar(
                    title = template.name,
                    contentModifier = Modifier.glassSearchBarTransition(searching) { searchAlpha.value },
                    navigationIcon = {
                        TopBarButton(GuiseIcons.Back, onClick = {
                            applySelectionChanges()
                            navigator.pop()
                        })
                    },
                    actions = {
                        TopBarButton(
                            icon = GuiseIcons.Search,
                            onClick = { searching = true },
                            description = stringResource(android.R.string.search_go),
                        )
                        GlassActionMenu(
                            icon = GuiseIcons.Options,
                            description = stringResource(R.string.action_template),
                            collapseOnSelection = false,
                            items = listOf(
                                DropdownItem(
                                    text = stringResource(R.string.display_system_apps),
                                    selected = displaySystemApps,
                                    onClick = { displaySystemApps = !displaySystemApps },
                                ),
                                DropdownItem(
                                    text = stringResource(R.string.also_search_for_package),
                                    selected = searchByPackageName,
                                    onClick = { searchByPackageName = !searchByPackageName },
                                ),
                            ),
                        )
                    },
                )
            },
        ) { padding ->
            PullToRefresh(
                isRefreshing = refreshing,
                onRefresh = ::refreshInstalledApps,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = searchAlpha.value },
                contentPadding = padding,
            ) {
                AppRows(
                    query = "",
                    state = listState,
                    contentPadding = PaddingValues(
                        top = padding.calculateTopPadding() + 6.dp,
                        bottom = padding.calculateBottomPadding() + UiSpacing.Gap,
                    ),
                )
            }
        }

        AppListSearchOverlay(
            expanded = searching,
            onDismiss = { searching = false },
            scrollOffset = {
                when {
                    resultsState.layoutInfo.totalItemsCount == 0 -> 0f
                    resultsState.firstVisibleItemIndex > 0 -> Float.MAX_VALUE
                    else -> resultsState.firstVisibleItemScrollOffset.toFloat()
                }
            },
        ) { query, padding ->
            LaunchedEffect(query) { if (searching) resultsState.scrollToItem(0) }
            AppRows(
                query = query,
                state = resultsState,
                contentPadding = padding,
                modifier = Modifier.navigationBarsPadding(),
            )
        }
    }

    pendingReplacement?.let { appInfo ->
        val currentSource = configsByPackage[appInfo.packageName]
            ?.parameterSignature()
            ?.let(templateNamesBySignature::get)
            ?: stringResource(R.string.template_custom_configuration)
        GuiseDialog(
            onDismissRequest = { pendingReplacement = null },
            title = stringResource(R.string.template_replace_title),
            text = {
                Text(
                    stringResource(
                        R.string.template_replace_message,
                        appInfo.label,
                        currentSource,
                    )
                )
            },
            confirmButton = {
                ActionButton(onClick = {
                    approvedReplacements[appInfo.packageName] = Unit
                    selects[appInfo.packageName] = Unit
                    pendingReplacement = null
                }) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                ActionButton(onClick = { pendingReplacement = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    DisposableEffect(template.configuration) {
        onDispose(::applySelectionChanges)
    }

}
