package com.houvven.guise.ui.routing.launcher

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.houvven.guise.BuildConfig
import com.houvven.guise.ContextAmbient
import com.houvven.guise.R
import com.houvven.guise.log.RuntimeLog
import com.houvven.guise.log.RuntimeLogStore
import com.houvven.guise.ui.GlobalSnackbarHost
import com.houvven.guise.ui.components.miuix.ActionButton
import com.houvven.guise.ui.components.miuix.FilterOption
import com.houvven.guise.ui.components.miuix.GuiseDialog
import com.houvven.guise.ui.components.miuix.TopBarButton
import com.houvven.guise.ui.components.miuix.UiSpacing
import com.houvven.guise.ui.components.simplify.SimplifyIcon
import com.houvven.guise.ui.utils.saveFileToDownloadDir
import com.houvven.ktx_xposed.logger.XposedLogger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class LogFilter {
    ALL,
    ERROR,
    INFO,
    DEBUG,
}

@Composable
internal fun LogScreen() {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val logs by RuntimeLogStore.logs.collectAsStateWithLifecycle(initialValue = emptyList())
    val syncState by RuntimeLogStore.syncState.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf(LogFilter.ALL) }
    var query by rememberSaveable { mutableStateOf("") }
    var detailedLogging by rememberSaveable {
        mutableStateOf(RuntimeLogStore.isDetailedLoggingEnabled())
    }
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { RuntimeLogStore.requestSync() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { RuntimeLogStore.requestSync() }

    val visibleLogs = remember(logs, filter, query) {
        logs.filter { log ->
            val matchesLevel = when (filter) {
                LogFilter.ALL -> true
                LogFilter.ERROR -> log.level == XposedLogger.Level.ERROR
                LogFilter.INFO -> log.level == XposedLogger.Level.INFO
                LogFilter.DEBUG -> log.level == XposedLogger.Level.DEBUG
            }
            val matchesQuery = query.isBlank() || listOf(
                log.packageName,
                log.processName,
                log.category,
                log.message,
                log.stackTrace,
            ).any { it.contains(query, ignoreCase = true) }
            matchesLevel && matchesQuery
        }
    }

    val scrollBehavior = MiuixScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LauncherTopBar(
                scrollBehavior = scrollBehavior,
                title = stringResource(R.string.action_log),
                actions = {
                    TopBarButton(
                        icon = Icons.Outlined.Delete,
                        onClick = { confirmClear = true },
                        enabled = logs.isNotEmpty(),
                    )
                    TopBarButton(
                        icon = Icons.Outlined.Save,
                        onClick = {
                            val snapshot = logs.toList()
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    val content = buildDiagnosticLog(context, snapshot)
                                    saveFileToDownloadDir(
                                        "Guise-log-${System.currentTimeMillis()}.log",
                                        content,
                                    )
                                }
                                result.onSuccess {
                                    GlobalSnackbarHost.showByDismissPrevious(
                                        resources.getString(R.string.save_success, it)
                                    )
                                }.onFailure {
                                    GlobalSnackbarHost.showOnErrorByDismissPrevious(
                                        resources.getString(
                                            R.string.save_failed,
                                            it.message.orEmpty(),
                                        )
                                    )
                                }
                            }
                        },
                        enabled = logs.isNotEmpty(),
                    )
                },
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(top = paddingValues.calculateTopPadding())
                .fillMaxSize(),
        ) {
            if (syncState.syncing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            DetailedLoggingControl(
                enabled = detailedLogging,
                connected = syncState.connected,
                onEnabledChange = { enabled ->
                    detailedLogging = enabled
                    RuntimeLogStore.setDetailedLogging(enabled)
                },
            )

            if (logs.isNotEmpty()) {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = UiSpacing.Page),
                    leadingIcon = { SimplifyIcon(Icons.Outlined.Search) },
                    label = stringResource(R.string.log_search_hint),
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = UiSpacing.Page, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        LogFilterChip(
                            selected = filter == LogFilter.ALL,
                            text = stringResource(R.string.log_filter_all),
                            onClick = { filter = LogFilter.ALL },
                        )
                    }
                    item {
                        LogFilterChip(
                            selected = filter == LogFilter.ERROR,
                            text = stringResource(R.string.log_filter_error),
                            onClick = { filter = LogFilter.ERROR },
                        )
                    }
                    item {
                        LogFilterChip(
                            selected = filter == LogFilter.INFO,
                            text = stringResource(R.string.log_filter_info),
                            onClick = { filter = LogFilter.INFO },
                        )
                    }
                    item {
                        LogFilterChip(
                            selected = filter == LogFilter.DEBUG,
                            text = stringResource(R.string.log_filter_debug),
                            onClick = { filter = LogFilter.DEBUG },
                        )
                    }
                }
            }

            if (visibleLogs.isEmpty()) {
                LogEmptyState(hasLogs = logs.isNotEmpty(), modifier = Modifier.weight(1f))
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        start = UiSpacing.Page,
                        top = 4.dp,
                        end = UiSpacing.Page,
                        bottom = paddingValues.calculateBottomPadding() + 12.dp + LocalDockPadding.current,
                    ),
                    verticalArrangement = Arrangement.spacedBy(UiSpacing.Gap),
                ) {
                    items(visibleLogs, key = RuntimeLog::id) { log ->
                        RuntimeLogCard(log, Modifier.animateItem())
                    }
                }
            }
        }
    }

    if (confirmClear) {
        GuiseDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.clear_logs_title)) },
            text = { Text(stringResource(R.string.clear_logs_message)) },
            dismissButton = {
                ActionButton(onClick = { confirmClear = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
            confirmButton = {
                ActionButton(onClick = {
                    confirmClear = false
                    RuntimeLogStore.clear()
                }) {
                    Text(stringResource(R.string.clear))
                }
            },
        )
    }
}

@Composable
private fun DetailedLoggingControl(
    enabled: Boolean,
    connected: Boolean,
    onEnabledChange: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = UiSpacing.Page)
            .padding(top = 6.dp, bottom = UiSpacing.Gap),
        color = MiuixTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier
                .clickable(enabled = connected) { onEnabledChange(!enabled) }
                .padding(horizontal = UiSpacing.Content, vertical = UiSpacing.Gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.detailed_logging),
                    style = MiuixTheme.textStyles.subtitle,
                )
                Text(
                    text = stringResource(
                        if (connected) {
                            R.string.detailed_logging_description
                        } else {
                            R.string.detailed_logging_unavailable
                        }
                    ),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onEnabledChange,
                enabled = connected,
            )
        }
    }
}

@Composable
private fun LogFilterChip(selected: Boolean, text: String, onClick: () -> Unit) {
    FilterOption(
        selected = selected,
        onClick = onClick,
        label = { Text(text) },
    )
}

@Composable
private fun LogEmptyState(hasLogs: Boolean, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UiSpacing.Gap),
        ) {
            SimplifyIcon(
                imageVector = Icons.Outlined.Description,
                modifier = Modifier.size(40.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Text(
                text = stringResource(
                    if (hasLogs) R.string.no_matching_logs else R.string.no_logs_found
                ),
                style = MiuixTheme.textStyles.subtitle,
            )
            if (!hasLogs) {
                Text(
                    text = stringResource(R.string.runtime_log_recording_notice),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun RuntimeLogCard(log: RuntimeLog, modifier: Modifier) {
    var expanded by rememberSaveable(log.id) { mutableStateOf(false) }
    val hasDetails = log.stackTrace.isNotBlank()
    val timeFormatter = remember { SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.getDefault()) }
    val levelColor = when (log.level) {
        XposedLogger.Level.ERROR -> MiuixTheme.colorScheme.error
        XposedLogger.Level.DEBUG -> MiuixTheme.colorScheme.primary
        else -> MiuixTheme.colorScheme.tertiaryContainer
    }
    val levelLabel = when (log.level) {
        XposedLogger.Level.ERROR -> stringResource(R.string.log_filter_error)
        XposedLogger.Level.DEBUG -> stringResource(R.string.log_filter_debug)
        else -> stringResource(R.string.log_filter_info)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MiuixTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(modifier = Modifier.padding(UiSpacing.Content)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = log.packageName,
                        style = MiuixTheme.textStyles.body1,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (log.processName != log.packageName) {
                        Text(
                            text = log.processName,
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    color = levelColor.copy(alpha = 0.12f),
                    contentColor = levelColor,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = levelLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MiuixTheme.textStyles.footnote2,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${timeFormatter.format(Date(log.timestamp))} · ${log.category}",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(6.dp))
            SelectionContainer {
                Text(
                    text = log.message,
                    style = MiuixTheme.textStyles.body2,
                )
            }
            if (hasDetails) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded }
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(
                            if (expanded) R.string.log_hide_details else R.string.log_show_details
                        ),
                        color = MiuixTheme.colorScheme.primary,
                        style = MiuixTheme.textStyles.footnote1,
                    )
                    SimplifyIcon(
                        imageVector = if (expanded) {
                            Icons.Outlined.ExpandLess
                        } else {
                            Icons.Outlined.ExpandMore
                        },
                        tint = MiuixTheme.colorScheme.primary,
                    )
                }
            }
            AnimatedVisibility(visible = expanded && hasDetails) {
                Column {
                    Spacer(Modifier.height(8.dp))
                    SelectionContainer {
                        Text(
                            text = log.stackTrace,
                            style = MiuixTheme.textStyles.footnote1,
                            fontFamily = FontFamily.Monospace,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        }
    }
}

private fun buildDiagnosticLog(context: android.content.Context, logs: List<RuntimeLog>): String {
    val service = ContextAmbient.xposedService
    val packageManager = context.packageManager
    val appPackage = packageManager.getPackageInfo(context.packageName, 0)
    val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.ROOT)
    return buildString {
        appendLine("Guise runtime diagnostic log")
        appendLine("Generated: ${formatter.format(Date())}")
        appendLine("Guise: ${BuildConfig.VERSION_NAME} (${appPackage.longVersionCode})")
        appendLine(
            "Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}); " +
                "${Build.MANUFACTURER} ${Build.MODEL}"
        )
        appendLine(
            "Xposed: ${service?.frameworkName ?: "unavailable"} " +
                "${service?.frameworkVersion.orEmpty()} (API ${service?.apiVersion ?: "unavailable"})"
        )
        logs.asSequence().map(RuntimeLog::packageName).distinct().sorted().forEach { packageName ->
            val version = runCatching { packageManager.getPackageInfo(packageName, 0) }
                .map { "${it.versionName.orEmpty()} (${it.longVersionCode})" }
                .getOrDefault("unavailable")
            appendLine("Target: $packageName $version")
        }
        appendLine("Entries: ${logs.size}")
        appendLine()
        logs.asReversed().forEach { log ->
            append(formatter.format(Date(log.timestamp)))
            append(" [${log.level}] ")
            append(log.packageName)
            append("/")
            append(log.processName)
            append(" ")
            append(log.category)
            append(": ")
            appendLine(log.message)
            if (log.stackTrace.isNotBlank()) appendLine(log.stackTrace)
        }
    }
}
