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
import com.houvven.guise.ui.components.miuix.GuiseTopBar
import com.houvven.guise.ui.components.miuix.TopBarButton
import com.houvven.guise.ui.routing.LocalNavController
import com.houvven.guise.xposed.config.ModuleConfigManager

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
        GuiseTopBar(
            title = stringResource(R.string.add_template),
            navigationIcon = {
                TopBarButton(Icons.AutoMirrored.Filled.ArrowBack, onClick = { navHostController.popBackStack() })
            },
            actions = {
                TopBarButton(Icons.Default.Delete, onClick = { moduleConfigManager.clear() })
                TopBarButton(Icons.Default.Save, onClick = {
                    moduleConfigManager.updateConfigFromState()
                    isSaveRequest.value = true
                })
            }
        )
    }
}
