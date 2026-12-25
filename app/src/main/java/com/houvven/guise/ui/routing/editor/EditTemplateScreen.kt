package com.houvven.guise.ui.routing.editor

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.houvven.guise.db.Template
import com.houvven.guise.ui.components.SaveEditTemplate
import com.houvven.guise.ui.components.miuix.GuiseTopBar
import com.houvven.guise.ui.components.miuix.TopBarButton
import com.houvven.guise.ui.routing.LocalNavController
import com.houvven.guise.xposed.config.ModuleConfig
import com.houvven.guise.xposed.config.ModuleConfigManager

@Composable
fun EditTemplateScreen(template: Template) {
    val navHostController = LocalNavController.current
    val moduleConfigManager = remember(template.id, template.configuration) {
        ModuleConfigManager.of(ModuleConfig.fromJson(template.configuration))
    }
    val isSaveRequest = remember { mutableStateOf(false) }
    val hasParameterChanges = moduleConfigManager.hasUnsavedChanges()

    SaveEditTemplate(
        dialogState = isSaveRequest,
        template = template,
        moduleConfig = moduleConfigManager.config,
        prepareConfigForSave = moduleConfigManager::updateConfigFromState,
        onSaved = { navHostController.popBackStack() },
    )

    ConfigEditorView(moduleConfigManager.state) {
        GuiseTopBar(
            title = template.name,
            navigationIcon = {
                TopBarButton(Icons.AutoMirrored.Filled.ArrowBack, onClick = { navHostController.popBackStack() })
            },
            actions = {
                TopBarButton(Icons.Default.Delete, onClick = { moduleConfigManager.clear() })
                TopBarButton(
                    icon = Icons.Default.Save,
                    enabled = hasParameterChanges,
                    onClick = { isSaveRequest.value = true },
                )
            }
        )
    }
}
