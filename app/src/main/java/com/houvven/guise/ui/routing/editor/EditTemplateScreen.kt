package com.houvven.guise.ui.routing.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.houvven.guise.db.Template
import com.houvven.guise.ui.components.SaveEditTemplate
import com.houvven.guise.ui.components.miuix.GuiseIcons
import com.houvven.guise.ui.components.miuix.GuiseTopBar
import com.houvven.guise.ui.components.miuix.TopBarButton
import com.houvven.guise.ui.routing.LocalNavigator
import com.houvven.guise.xposed.config.ModuleConfig
import com.houvven.guise.xposed.config.ModuleConfigManager

@Composable
fun EditTemplateScreen(template: Template) {
    val navHostController = LocalNavigator.current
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
        onSaved = { navHostController.pop() },
    )

    ConfigEditorView(moduleConfigManager.state) {
        GuiseTopBar(
            title = template.name,
            navigationIcon = {
                TopBarButton(GuiseIcons.Back, onClick = { navHostController.pop() })
            },
            actions = {
                ClearParametersButton(moduleConfigManager::clear)
                TopBarButton(
                    icon = GuiseIcons.Save,
                    enabled = hasParameterChanges || template.type == Template.Type.EXCLUSIVE,
                    onClick = { isSaveRequest.value = true },
                )
            }
        )
    }
}
