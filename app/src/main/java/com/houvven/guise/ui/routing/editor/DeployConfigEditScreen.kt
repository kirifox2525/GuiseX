package com.houvven.guise.ui.routing.editor

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.houvven.guise.R
import com.houvven.guise.module.ktx.showToast
import com.houvven.guise.ui.GlobalSnackbarHost
import com.houvven.guise.ui.components.SaveTemplate
import com.houvven.guise.ui.components.miuix.ActionButton
import com.houvven.guise.ui.components.miuix.GlassActionMenu
import com.houvven.guise.ui.components.miuix.GuiseDialog
import com.houvven.guise.ui.components.miuix.GuiseIcons
import com.houvven.guise.ui.components.miuix.GuiseTopBar
import com.houvven.guise.ui.components.miuix.TopBarButton
import com.houvven.guise.ui.components.miuix.UiSpacing
import com.houvven.guise.ui.routing.EntryBackHandler
import com.houvven.guise.ui.routing.launcher.LocalLauncherTabExit
import com.houvven.guise.ui.utils.oneClickRandom
import com.houvven.guise.xposed.config.ModuleConfig
import com.houvven.guise.xposed.config.ModuleConfigManager
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class EditorExitDialog {
    NONE,
    SAVE_CHANGES,
    APPLY_CHANGES,
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun DeployConfigEditScreen(
    name: String,
    packageName: String,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val moduleConfigManager = remember(packageName) {
        ModuleConfigManager.of(ModuleConfig.get(packageName))
    }
    val isSaveRequest = remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val resetPendingMessage = stringResource(R.string.config_reset_pending_save)
    var exitDialog by rememberSaveable { mutableStateOf(EditorExitDialog.NONE) }
    var savedChangesNeedApply by rememberSaveable { mutableStateOf(false) }
    var savedSnapshotGeneration by remember { mutableIntStateOf(0) }
    val hasUnsavedChanges by remember(moduleConfigManager, savedSnapshotGeneration) {
        derivedStateOf(moduleConfigManager::hasUnsavedChanges)
    }
    val requiresExitDecision = hasUnsavedChanges || savedChangesNeedApply
    var afterExit by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun leaveEditor() {
        exitDialog = EditorExitDialog.NONE
        val onExited = afterExit
        afterExit = null
        onExit()
        onExited?.invoke()
    }

    fun requestApplyChoice() {
        val hasRunningHookedTarget = moduleConfigManager.hasRunningHookedTarget()
        if (moduleConfigManager.hasNoConfiguredParameters() &&
            moduleConfigManager.config.enabled
        ) {
            moduleConfigManager.setEnabled(false)
        }
        if (hasRunningHookedTarget == false) {
            leaveEditor()
        } else {
            exitDialog = EditorExitDialog.APPLY_CHANGES
        }
    }

    fun requestExit() {
        when {
            hasUnsavedChanges ->
                exitDialog = EditorExitDialog.SAVE_CHANGES

            savedChangesNeedApply -> requestApplyChoice()
            else -> leaveEditor()
        }
    }

    // Tablet tab selection follows the same save/discard path as the editor's Back button.
    val tabExit = LocalLauncherTabExit.current
    val exitToTab by rememberUpdatedState<(afterExit: () -> Unit) -> Unit> { selectTab ->
        afterExit = selectTab
        requestExit()
    }
    DisposableEffect(tabExit) {
        val exit: ((() -> Unit) -> Unit) = { exitToTab(it) }
        tabExit?.requestExit = exit
        onDispose {
            if (tabExit?.requestExit === exit) tabExit.requestExit = null
        }
    }

    fun saveChanges() {
        val changed = moduleConfigManager.hasUnsavedChanges()
        moduleConfigManager.save()
        savedSnapshotGeneration++
        if (changed) savedChangesNeedApply = true
    }

    fun runProcessAction(action: suspend () -> Result<Unit>) {
        exitDialog = EditorExitDialog.NONE
        coroutineScope.launch {
            action().onFailure {
                // The fallback opens the system app-info page, where Guise's Snackbar is invisible.
                context.showToast(
                    it.message ?: it.toString(),
                    Toast.LENGTH_LONG,
                )
            }
            leaveEditor()
        }
    }

    // Let NavHost animate ordinary Back; intercept only if a decision is required.
    EntryBackHandler(enabled = requiresExitDecision) { requestExit() }

    SaveTemplate(isSaveRequest, moduleConfigManager.config)

    Surface(modifier = Modifier.fillMaxSize(), color = MiuixTheme.colorScheme.surface) {
        ConfigEditorView(moduleConfigManager.state) {
            GuiseTopBar(
                title = name,
                navigationIcon = {
                    TopBarButton(GuiseIcons.Back, onClick = ::requestExit)
                },
                actions = {
                    TopBarButton(GuiseIcons.Delete, onClick = {
                        moduleConfigManager.clear()
                        GlobalSnackbarHost.showByDismissPrevious(resetPendingMessage)
                    })

                    TopBarButton(
                        icon = GuiseIcons.Save,
                        onClick = {
                            saveChanges()
                            GlobalSnackbarHost.showSuccess()
                        },
                        enabled = hasUnsavedChanges,
                    )

                    GlassActionMenu(
                        icon = GuiseIcons.More,
                        description = stringResource(R.string.action_deploy),
                        items = listOf(
                            DropdownItem(text = stringResource(R.string.one_click_random), onClick = {
                                coroutineScope.launch { oneClickRandom(moduleConfigManager.state, context) }
                            }),
                            DropdownItem(text = stringResource(R.string.save_as_template), onClick = {
                                isSaveRequest.value = true
                            }),
                        ),
                    )
                }
            )
        }
    }

    GuiseDialog(
        show = exitDialog == EditorExitDialog.SAVE_CHANGES,
        onDismissRequest = {
            exitDialog = EditorExitDialog.NONE
            afterExit = null
        },
        title = stringResource(R.string.unsaved_config_title),
        text = { Text(stringResource(R.string.unsaved_config_message, name)) },
        confirmButton = {
            ActionButton(onClick = {
                saveChanges()
                requestApplyChoice()
            }) {
                Text(stringResource(R.string.save_changes))
            }
        },
        dismissButton = {
            ActionButton(onClick = {
                if (savedChangesNeedApply) requestApplyChoice() else leaveEditor()
            }) {
                Text(stringResource(R.string.discard_changes))
            }
        },
    )

    GuiseDialog(
        show = exitDialog == EditorExitDialog.APPLY_CHANGES,
        onDismissRequest = {},
        title = stringResource(R.string.apply_config_title),
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(UiSpacing.Gap)) {
                Text(stringResource(R.string.apply_config_message, name))
                ActionButton(
                    onClick = { runProcessAction { moduleConfigManager.stopApp() } },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.stop_app)) }
            }
        },
        confirmButton = {
            ActionButton(onClick = {
                runProcessAction { moduleConfigManager.restartApp() }
            }) {
                Text(stringResource(R.string.restart_app))
            }
        },
        dismissButton = {
            ActionButton(onClick = ::leaveEditor) {
                Text(stringResource(R.string.ignore))
            }
        },
    )
}
