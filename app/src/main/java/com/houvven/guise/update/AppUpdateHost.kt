package com.houvven.guise.update

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.houvven.guise.ContextAmbient
import com.houvven.guise.R
import com.houvven.guise.module.ktx.showToast
import com.houvven.guise.ui.GlobalSnackbarHost
import com.houvven.guise.ui.appVersionLabel
import com.houvven.guise.ui.components.miuix.LocalSceneBackdrop
import com.houvven.guise.ui.components.miuix.glassSheetScroll
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

object AppUpdateManager {
    private val updater = AppUpdater()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val startupStarted = AtomicBoolean(false)
    private var manualResultRequested = false

    var checking by mutableStateOf(false)
        private set
    var availableUpdate by mutableStateOf<UpdateInfo?>(null)
        private set
    var detectedUpdate by mutableStateOf<UpdateInfo?>(null)
        private set

    fun check(manual: Boolean) {
        if (checking) {
            manualResultRequested = manualResultRequested || manual
            return
        }
        manualResultRequested = manual
        checking = true
        scope.launch {
            val result = runCatching { updater.check() }
            checking = false
            val reportResult = manualResultRequested
            manualResultRequested = false
            result.onSuccess { info ->
                if (updater.isNewer(info)) {
                    if (reportResult || !UpdatePromptPreferences.isIgnored(ContextAmbient.current, info.versionCode)) {
                        detectedUpdate = info
                        availableUpdate = info
                    }
                } else if (reportResult) {
                    detectedUpdate = null
                    GlobalSnackbarHost.showByDismissPrevious(
                        ContextAmbient.current.getString(
                            R.string.update_already_latest,
                            appVersionLabel,
                        ),
                    )
                }
            }.onFailure {
                if (reportResult) {
                    val context = ContextAmbient.current
                    context.showToast(context.getString(R.string.update_check_failed))
                }
            }
        }
    }

    fun startStartupCheck() {
        if (!startupStarted.compareAndSet(false, true)) return
        scope.launch {
            delay(1_500L)
            check(manual = false)
        }
    }

    fun dismiss() {
        availableUpdate = null
    }

    fun ignore(info: UpdateInfo) {
        UpdatePromptPreferences.ignore(ContextAmbient.current, info.versionCode)
        detectedUpdate = null
        availableUpdate = null
    }
}

@Composable
fun AppUpdateHost() {
    LaunchedEffect(Unit) { AppUpdateManager.startStartupCheck() }
    val available = AppUpdateManager.availableUpdate
    var lastUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    SideEffect { if (available != null) lastUpdate = available }
    val info = available ?: lastUpdate ?: return
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val downloadFailedMessage = stringResource(R.string.update_download_failed)
    val updater = remember { AppUpdater() }
    var downloadId by remember(info.versionCode) { mutableStateOf<Long?>(null) }
    var readyDownloadId by remember(info.versionCode) { mutableStateOf<Long?>(null) }
    var progress by remember(info.versionCode) { mutableStateOf<Float?>(null) }
    var error by remember(info.versionCode) { mutableStateOf<String?>(null) }

    LaunchedEffect(info.versionCode) {
        UpdateInstaller.pending(context, info.versionCode, info.apkSha256)
            .takeIf {
                it >= 0L &&
                    UpdateInstaller.isSuccessful(context, it) &&
                    UpdateInstaller.isVerified(
                        context,
                        it,
                        info.apkSha256,
                        info.versionCode,
                    )
            }
            ?.let { readyDownloadId = it }
    }

    LaunchedEffect(downloadId) {
        val id = downloadId ?: return@LaunchedEffect
        while (true) {
            val state = updater.downloadProgress(context, id)
            if (state == null) {
                val nextDownloadId = updater.retryNextDownload(context, id)
                downloadId = nextDownloadId
                progress = null
                if (nextDownloadId == null) error = downloadFailedMessage
                return@LaunchedEffect
            }
            progress = state.fraction
            when {
                state.active -> delay(400L)
                state.successful -> {
                    val verified = UpdateInstaller.isVerified(
                        context,
                        id,
                        updater.expectedSha256(context),
                        info.versionCode,
                    )
                    if (!verified) {
                        val nextDownloadId = updater.retryNextDownload(context, id)
                        downloadId = nextDownloadId
                        progress = null
                        if (nextDownloadId == null) error = downloadFailedMessage
                        return@LaunchedEffect
                    }
                    downloadId = null
                    progress = null
                    readyDownloadId = id
                    UpdateInstaller.markReady(
                        context = context,
                        downloadId = id,
                        versionCode = info.versionCode,
                        sha256 = info.apkSha256,
                    )
                    if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        val installedWithRoot = UpdateInstaller.silentInstallWithRoot(context, id)
                        if (!installedWithRoot) {
                            val launched = (context as? Activity)?.let { activity ->
                                UpdateInstaller.launchInstaller(activity, id)
                            } ?: false
                            if (!launched) UpdateInstallActivity.open(context, id)
                        }
                    }
                    AppUpdateManager.dismiss()
                    return@LaunchedEffect
                }
                else -> {
                    val nextDownloadId = updater.retryNextDownload(context, id)
                    downloadId = nextDownloadId
                    progress = null
                    if (nextDownloadId == null) error = downloadFailedMessage
                    return@LaunchedEffect
                }
            }
        }
    }
    val backdrop = LocalSceneBackdrop.current
    val useProgressiveBlur = backdrop != null
    val notesScroll = rememberScrollState()
    val layoutDirection = LocalLayoutDirection.current
    GlassBottomSheet(
        show = available != null,
        backdrop = backdrop,
        progressiveBlur = useProgressiveBlur,
        scrollOffset = { notesScroll.value.toFloat() },
        onDismissRequest = AppUpdateManager::dismiss,
        onDismissFinished = { if (AppUpdateManager.availableUpdate == null) lastUpdate = null },
        title = stringResource(R.string.update_available_title, info.versionName),
    ) { insets ->
        val headerInset = insets.calculateTopPadding()
        val scrollableHeaderInset = if (useProgressiveBlur) headerInset else 0.dp
        val maxBodyHeight = (configuration.screenHeightDp * 0.5f - 60f).coerceAtLeast(180f).dp
        Column(
            modifier = Modifier
                .padding(
                    start = insets.calculateStartPadding(layoutDirection),
                    top = headerInset - scrollableHeaderInset,
                    end = insets.calculateEndPadding(layoutDirection),
                    bottom = insets.calculateBottomPadding(),
                )
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
                .heightIn(max = maxBodyHeight + scrollableHeaderInset),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.fillMaxWidth().weight(1f)) {
                // The frame stays below the title while its text can scroll under the glass header.
                GlassCard(Modifier.matchParentSize().padding(top = scrollableHeaderInset)) {}
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .glassSheetScroll(notesScroll, PaddingValues(top = scrollableHeaderInset), useProgressiveBlur)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        stringResource(R.string.update_notes),
                        style = MiuixTheme.textStyles.subtitle,
                    )
                    if (info.notes.isNotBlank()) {
                        UpdateNotesText(info.notes)
                    }
                    error?.let {
                        Text(it, color = MiuixTheme.colorScheme.error)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassDialogButton(onClick = { AppUpdateManager.ignore(info) }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.update_ignore_version))
                }
                GlassDialogButton(onClick = AppUpdateManager::dismiss, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.update_later))
                }
            }
            GlassDialogButton(
                modifier = Modifier.fillMaxWidth(),
                role = GlassDialogButtonRole.Primary,
                enabled = downloadId == null,
                onClick = {
                    error = null
                    val readyId = readyDownloadId
                    if (readyId != null) {
                        UpdateInstallActivity.open(context, readyId)
                    } else {
                        runCatching { updater.download(context, info) }
                            .onSuccess { downloadId = it }
                            .onFailure {
                                error = it.message ?: downloadFailedMessage
                            }
                    }
                },
            ) {
                if (downloadId != null) {
                    val currentProgress = progress
                    if (currentProgress != null) {
                        CircularProgressIndicator(
                            progress = { currentProgress },
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.update_downloading))
                } else {
                    Text(
                        stringResource(
                            if (readyDownloadId != null) {
                                R.string.update_install
                            } else {
                                R.string.update_action
                            },
                        ),
                    )
                }
            }
        }
    }
}
