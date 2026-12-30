package com.houvven.guise.ui.routing.template

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.houvven.guise.R
import com.houvven.guise.db.Template
import com.houvven.guise.module.ktx.showToast
import com.houvven.guise.ui.components.miuix.ActionButton
import com.houvven.guise.ui.components.miuix.GuiseDialog
import com.houvven.guise.xposed.config.ModuleConfig
import com.houvven.guise.xposed.config.ModuleConfigManager
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun EnableTemplateDialog(state: MutableState<Boolean>, template: Template) {
    val resources = LocalResources.current
    val context = LocalContext.current
    GuiseDialog(
        show = state.value,
        title = stringResource(R.string.notice),
        text = { Text(text = stringResource(R.string.enable_template_question)) },
        onDismissRequest = { state.value = false },
        confirmButton = {
            ActionButton(onClick = {
                val packageName = requireNotNull(template.packageName)
                val config = ModuleConfig.fromJson(template.configuration)
                    .copy(packageName = packageName, enabled = true, appliedTemplateId = template.id)
                ModuleConfigManager.of(config).setEnabled(true)
                state.value = false
                context.showToast(resources.getString(R.string.operation_successful))
            }) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            ActionButton(onClick = { state.value = false }) {
                Text(stringResource(R.string.cancel))
            }
        }
    )

}
