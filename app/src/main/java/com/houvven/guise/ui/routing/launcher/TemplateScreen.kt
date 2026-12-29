package com.houvven.guise.ui.routing.launcher

import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.houvven.guise.R
import com.houvven.guise.db.Template
import com.houvven.guise.db.TemplateTransfer
import com.houvven.guise.ui.GlobalSnackbarHost
import com.houvven.guise.ui.components.AppIcon
import com.houvven.guise.ui.components.ListNavigationArrow
import com.houvven.guise.ui.components.ListTypeTag
import com.houvven.guise.ui.components.miuix.GlassActionMenu
import com.houvven.guise.ui.components.miuix.GuiseIcons
import com.houvven.guise.ui.components.miuix.ActionButton
import com.houvven.guise.ui.components.miuix.GuiseDialog
import com.houvven.guise.ui.components.miuix.GuisePageScaffold
import com.houvven.guise.ui.components.miuix.TopBarButton
import com.houvven.guise.ui.components.miuix.UiSpacing
import com.houvven.guise.ui.components.miuix.rememberSceneBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import com.houvven.guise.ui.components.simplify.SimplifyIcon
import com.houvven.guise.ui.routing.LauncherState
import com.houvven.guise.ui.routing.LocalNavigator
import com.houvven.guise.ui.routing.GuiseRoute
import com.houvven.guise.ui.routing.open
import com.houvven.guise.ui.routing.template.EnableTemplateDialog
import com.houvven.guise.ui.utils.encodeTemplateQrBitmaps
import com.houvven.guise.ui.utils.saveBitmapToDownloadDir
import com.houvven.guise.xposed.PackageConfig
import com.houvven.guise.xposed.config.ModuleConfig
import com.houvven.guise.xposed.config.ModuleConfigManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.houvven.guise.ui.theme.centeredLabel
import com.houvven.guise.ui.theme.itemTitle
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import com.houvven.guise.ui.components.TemplateTypeTabs
import top.yukonga.miuix.kmp.theme.MiuixTheme

private object TemplateTypeFilter {
    const val ALL = -1
    const val COMMON = Template.Type.COMMON
    const val EXCLUSIVE = Template.Type.EXCLUSIVE
}

@Composable
private fun TemplateCard(
    template: Template,
    appliedAppCount: Int?,
    resumeGeneration: Int,
    modifier: Modifier,
    onRequestEnable: (Template) -> Unit,
) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val isExclusive = template.type == Template.Type.EXCLUSIVE
    val packageName = template.packageName.orEmpty()
    val installed = remember(isExclusive, packageName, resumeGeneration) {
        !isExclusive || (packageName.isNotBlank() && runCatching {
            context.packageManager.getApplicationInfo(packageName, 0)
        }.isSuccess)
    }
    var confirmDelete by remember { mutableStateOf(false) }

    fun exportQr() {
        scope.launch {
            val result = runCatching {
                val bitmaps = withContext(Dispatchers.Default) {
                    encodeTemplateQrBitmaps(TemplateTransfer.encode(listOf(template)))
                }
                try {
                    withContext(Dispatchers.IO) {
                        bitmaps.mapIndexed { index, bitmap ->
                            val suffix = if (bitmaps.size == 1) "" else
                                "-part-${index + 1}-of-${bitmaps.size}"
                            saveBitmapToDownloadDir(
                                "Guise-Template-${template.id}$suffix.png",
                                bitmap,
                            ).getOrThrow()
                        }.last()
                    }
                } finally {
                    bitmaps.forEach(Bitmap::recycle)
                }
            }
            result.onSuccess {
                GlobalSnackbarHost.showByDismissPrevious(
                    resources.getString(R.string.export_success, it)
                )
            }.onFailure {
                GlobalSnackbarHost.showOnErrorByDismissPrevious(
                    resources.getString(R.string.export_failed, it.message.orEmpty())
                )
            }
        }
    }

    val exclusiveEnabled = installed && appliedAppCount == 1

    fun toggleExclusive(enable: Boolean) {
        if (!installed) {
            GlobalSnackbarHost.showOnErrorByDismissPrevious(
                resources.getString(R.string.exclusive_template_app_not_installed)
            )
        } else if (enable) {
            onRequestEnable(template)
        } else {
            val current = ModuleConfig.get(packageName)
            if (current.enabled && current.hasSameParameters(ModuleConfig.fromJson(template.configuration))) {
                ModuleConfigManager.of(current).setEnabled(false)
            }
        }
    }

    val content = @Composable {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = UiSpacing.Content, vertical = UiSpacing.Gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val iconModifier = Modifier.size(36.dp)
            when {
                !isExclusive -> Box(iconModifier, contentAlignment = Alignment.Center) {
                    SimplifyIcon(GuiseIcons.Notes, Modifier.size(24.dp))
                }
                !installed -> SimplifyIcon(GuiseIcons.Unavailable, iconModifier)
                else -> AppIcon(packageName, iconModifier)
            }
            Spacer(modifier = Modifier.width(UiSpacing.Gap))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = template.name,
                        modifier = Modifier.weight(1f, fill = false),
                        style = MiuixTheme.textStyles.itemTitle.centeredLabel(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ListTypeTag(
                        label = stringResource(
                            if (isExclusive) R.string.template_badge_exclusive else R.string.template_badge_common,
                        ).uppercase(),
                        inlineTitle = true,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = template.description.orEmpty().ifBlank { "" },
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    minLines = 1,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isExclusive) {
                Switch(
                    modifier = Modifier.padding(start = 8.dp),
                    checked = exclusiveEnabled,
                    enabled = installed && appliedAppCount != null,
                    onCheckedChange = ::toggleExclusive,
                )
            } else {
                val count = appliedAppCount ?: 0
                Text(
                    modifier = Modifier.padding(start = 8.dp),
                    text = pluralStringResource(
                        R.plurals.template_applied_app_count,
                        count,
                        count,
                    ),
                    style = MiuixTheme.textStyles.footnote1.centeredLabel(),
                    color = if (count > 0) {
                        MiuixTheme.colorScheme.primary
                    } else {
                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                    },
                    maxLines = 1,
                )
                ListNavigationArrow()
            }
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        showIndication = true,
        onClick = {
            if (isExclusive) {
                if (appliedAppCount != null) toggleExclusive(!exclusiveEnabled)
            } else {
                navigator.open(GuiseRoute.EnableTemplate(template.copy()))
            }
        },
    ) {
        content()
        Column(Modifier.padding(horizontal = UiSpacing.Content)) {
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = UiSpacing.Gap),
                horizontalArrangement = Arrangement.spacedBy(UiSpacing.ActionGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(UiSpacing.ActionGap),
                    verticalArrangement = Arrangement.spacedBy(UiSpacing.ActionGap),
                ) {
                    TemplateAction(GuiseIcons.OriginalAuthor, stringResource(R.string.edit)) {
                        navigator.open(GuiseRoute.EditTemplate(template.copy()))
                    }
                    TemplateAction(GuiseIcons.Share, stringResource(R.string.export_data), ::exportQr)
                }
                TemplateAction(GuiseIcons.Delete, stringResource(R.string.delete)) {
                    confirmDelete = true
                }
            }
        }
    }
    if (confirmDelete) {
        GuiseDialog(
            onDismissRequest = { confirmDelete = false },
            title = stringResource(R.string.delete),
            text = { Text(template.name) },
            dismissButton = {
                ActionButton(onClick = { confirmDelete = false }) { Text(stringResource(android.R.string.cancel)) }
            },
            confirmButton = {
                ActionButton(onClick = {
                    confirmDelete = false
                    LauncherState.deleteTemplate(template)
                }) { Text(stringResource(R.string.delete)) }
            },
        )
    }
}

@Composable
private fun TemplateAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        minWidth = 0.dp,
        minHeight = 36.dp,
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SimplifyIcon(icon, Modifier.size(16.dp))
            Text(label, style = MiuixTheme.textStyles.body2.centeredLabel())
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TemplateScreen() {
    val typeFilter = rememberSaveable { mutableIntStateOf(TemplateTypeFilter.ALL) }
    val requestEnable = remember { mutableStateOf(false) }
    val requestEnableTemplate = remember { mutableStateOf<Template?>(null) }
    val context = LocalContext.current
    val resources = LocalResources.current
    val navController = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val templates = LauncherState.templates.value
    val configurationRevision by PackageConfig.configurationRevision.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeGeneration by remember { mutableIntStateOf(0) }
    var appliedCounts by remember(templates) { mutableStateOf<Map<String, Int>>(emptyMap()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeGeneration++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(templates, configurationRevision, resumeGeneration) {
        appliedCounts = withContext(Dispatchers.IO) {
            val enabled = ModuleConfig.getAllSaved().filter { it.enabled }
            val byPackage = enabled.associateBy { it.packageName }
            val usageBySignature = enabled.groupingBy(ModuleConfig::parameterSignature).eachCount()
            templates.associate { template ->
                val config = ModuleConfig.fromJson(template.configuration)
                val count = if (template.type == Template.Type.EXCLUSIVE) {
                    val current = byPackage[template.packageName.orEmpty()]
                    if (current?.hasSameParameters(config) == true) 1 else 0
                } else {
                    usageBySignature[config.parameterSignature()] ?: 0
                }
                template.id to count
            }
        }
    }

    val listState = rememberLazyListState()
    val scrollBehavior = MiuixScrollBehavior()
    val topBar = @Composable {
        var transferDialog by remember { mutableStateOf<TemplateTransferMode?>(null) }
        LauncherTopBar(
            scrollBehavior = scrollBehavior,
            title = stringResource(R.string.action_template),
            actions = {
                TopBarButton(
                    icon = GuiseIcons.Add,
                    description = stringResource(R.string.add_template),
                    onClick = {
                        navController.open(GuiseRoute.AddTemplate)
                    },
                )
                GlassActionMenu(
                    icon = GuiseIcons.More,
                    description = stringResource(R.string.action_template),
                    items = listOf(
                        DropdownItem(text = stringResource(R.string.import_data), onClick = {
                            transferDialog = TemplateTransferMode.IMPORT
                        }),
                        DropdownItem(text = stringResource(R.string.export_data), onClick = {
                            transferDialog = TemplateTransferMode.EXPORT
                        }),
                    ),
                )
                transferDialog?.let { mode ->
                    TemplateTransferDialog(
                        mode = mode,
                        onDismiss = { transferDialog = null },
                        onScanQr = {
                            navController.open(GuiseRoute.ScanTemplateQr)
                        },
                    )
                }
            },
        )
    }

    // Capture the background separately so the filters never sample their own layer.
    val filterBackdrop = rememberSceneBackdrop()

    @Composable
    fun TypeFilter() {
        val commonCount = templates.count { it.type == Template.Type.COMMON }
        val exclusiveCount = templates.count { it.type == Template.Type.EXCLUSIVE }

        val filters = listOf(TemplateTypeFilter.ALL, TemplateTypeFilter.COMMON, TemplateTypeFilter.EXCLUSIVE)
        TemplateTypeTabs(
            backdrop = filterBackdrop,
            tabs = listOf(
                stringResource(R.string.template_type_with_count, stringResource(R.string.template_type_all), templates.size),
                stringResource(R.string.template_type_with_count, stringResource(R.string.template_type_common), commonCount),
                stringResource(R.string.template_type_with_count, stringResource(R.string.template_type_app), exclusiveCount),
            ),
            selectedIndex = filters.indexOf(typeFilter.intValue).coerceAtLeast(0),
            onSelect = { typeFilter.intValue = filters[it] },
            modifier = Modifier.fillMaxWidth()
                .padding(top = 6.dp),
        )
    }

    GuisePageScaffold(
        isContentScrolled = { listState.canScrollBackward },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = topBar,
    ) { paddingValues ->
        if (filterBackdrop != null) Box(Modifier.fillMaxSize().layerBackdrop(filterBackdrop))
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = UiSpacing.Page,
                end = UiSpacing.Page,
                top = paddingValues.calculateTopPadding(),
                bottom = paddingValues.calculateBottomPadding() + UiSpacing.Gap + LocalDockPadding.current,
            ),
            verticalArrangement = Arrangement.spacedBy(UiSpacing.Gap),
        ) {
            item(key = "filters") { TypeFilter() }
            val visibleTemplates = if (typeFilter.intValue == TemplateTypeFilter.ALL) {
                templates
            } else {
                templates.filter { it.type == typeFilter.intValue }
            }
            items(visibleTemplates, key = { it.id }) { template ->
                TemplateCard(
                    modifier = Modifier.animateItem(),
                    template = template,
                    appliedAppCount = appliedCounts[template.id],
                    resumeGeneration = resumeGeneration,
                    onRequestEnable = {
                        requestEnableTemplate.value = it
                        requestEnable.value = true
                    },
                )
            }
        }

        requestEnableTemplate.value?.let {
            EnableTemplateDialog(state = requestEnable, template = it)
        }
    }
}
