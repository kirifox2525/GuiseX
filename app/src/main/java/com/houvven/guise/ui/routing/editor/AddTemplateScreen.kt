package com.houvven.guise.ui.routing.editor

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.houvven.guise.R
import com.houvven.guise.ui.components.SaveTemplate
import com.houvven.guise.ui.components.simplify.SimplifyIcon
import com.houvven.guise.ui.routing.LocalNavController
import com.houvven.guise.xposed.config.ModuleConfigManager
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTopAppBar

@Composable
fun AddTemplateScreen() {
    val navHostController = LocalNavController.current
    val moduleConfigManager = remember { ModuleConfigManager.empty() }
    val isSaveRequest = remember { mutableStateOf(false) }

    SaveTemplate(
        dialogState = isSaveRequest,
        moduleConfig = moduleConfigManager.config,
        onSaved = { navHostController.popBackStack() },
    )

    ConfigEditorView(moduleConfigManager.state) {
        SmallTopAppBar(
            title = stringResource(R.string.add_template),
            navigationIcon = {
                IconButton(onClick = { navHostController.popBackStack() }) {
                    SimplifyIcon(Icons.AutoMirrored.Filled.ArrowBack)
                }
            },
            actions = {
                IconButton(onClick = { moduleConfigManager.clear() }) {
                    SimplifyIcon(Icons.Default.Delete)
                }
                IconButton(onClick = {
                    moduleConfigManager.updateConfigFromState()
                    isSaveRequest.value = true
                }) {
                    SimplifyIcon(Icons.Default.Save)
                }
            }
        )
    }
}
