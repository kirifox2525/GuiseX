package com.houvven.guise.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.houvven.guise.R
import com.houvven.guise.db.Template
import com.houvven.guise.module.ktx.showToast
import com.houvven.guise.ui.components.miuix.ActionButton
import com.houvven.guise.ui.components.miuix.GuiseDialog
import com.houvven.guise.ui.components.miuix.UiSpacing
import com.houvven.guise.ui.components.miuix.configTextFieldColors
import com.houvven.guise.ui.routing.LauncherState
import com.houvven.guise.xposed.config.ModuleConfig
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import com.houvven.guise.ui.theme.centeredLabel
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassTabRow
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun TemplateTypeTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
) {
    val styles = MiuixTheme.textStyles
    MiuixTheme(
        textStyles = styles.copy(
            subtitle = styles.subtitle.centeredLabel(0.14f),
            body2 = styles.body2.centeredLabel(0.14f),
        ),
    ) {
        GlassTabRow(
            backdrop = backdrop,
            tabs = tabs,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            modifier = modifier,
        )
    }
}

@Composable
private fun TemplateTypeSelector(
    type: Int,
    onTypeChanged: (Int) -> Unit,
) {
    val options = listOf(
        Template.Type.COMMON to stringResource(R.string.template_type_common),
        Template.Type.EXCLUSIVE to stringResource(R.string.template_type_app),
    )
    TemplateTypeTabs(
        tabs = options.map { it.second },
        selectedIndex = options.indexOfFirst { it.first == type }.coerceAtLeast(0),
        onSelect = { onTypeChanged(options[it].first) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun SaveTemplate(
    dialogState: MutableState<Boolean>,
    moduleConfig: ModuleConfig,
    onSaved: () -> Unit = {},
) {

    if (dialogState.value.not()) return

    var type by remember { mutableIntStateOf(Template.Type.COMMON) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val context = LocalContext.current
    val requiredMessage = stringResource(R.string.template_name_required)
    var packageName by remember { mutableStateOf(moduleConfig.packageName) }

    GuiseDialog(
        onDismissRequest = { dialogState.value = false },
        title = stringResource(R.string.save_template),
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(UiSpacing.Gap)) {
                TemplateTypeSelector(type = type, onTypeChanged = { type = it })
                if (type == Template.Type.EXCLUSIVE && moduleConfig.packageName.isBlank()) {
                    TextField(
                        colors = configTextFieldColors(),
                        value = packageName,
                        onValueChange = { packageName = it },
                        singleLine = true,
                        label = stringResource(R.string.package_name),
                        cornerRadius = 12.dp
                    )
                }
                TextField(
                    colors = configTextFieldColors(),
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = stringResource(R.string.name),
                    cornerRadius = 12.dp,
                )
                TextField(
                    colors = configTextFieldColors(),
                    value = description,
                    onValueChange = { description = it },
                    label = stringResource(R.string.description),
                    modifier = Modifier.height(150.dp),
                    cornerRadius = 12.dp
                )
            }
        },
        confirmButton = {
            ActionButton(onClick = {
                if (name.isBlank()) {
                    context.showToast(requiredMessage, Toast.LENGTH_SHORT)
                    return@ActionButton
                }
                Template(
                    name = name,
                    description = description,
                    type = type,
                    configuration = moduleConfig.toTemplateJson()
                ).also {
                    if (packageName.isNotBlank()) it.packageName = packageName
                }.let {
                    LauncherState.addTemplate(it)
                }

                dialogState.value = false
                onSaved()
            }) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            ActionButton(onClick = {
                dialogState.value = false
            }) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
fun SaveEditTemplate(
    dialogState: MutableState<Boolean>,
    template: Template,
    moduleConfig: ModuleConfig,
    prepareConfigForSave: () -> Unit = {},
    onSaved: () -> Unit = {},
) {

    if (dialogState.value.not()) return

    var type by remember { mutableIntStateOf(template.type) }
    var name by remember { mutableStateOf(template.name) }
    var description by remember { mutableStateOf(template.description ?: "") }
    val resources = LocalResources.current
    val context = LocalContext.current
    val requiredMessage = stringResource(R.string.template_name_required)
    var packageName by remember { mutableStateOf(template.packageName ?: "") }

    GuiseDialog(
        onDismissRequest = { dialogState.value = false },
        title = stringResource(R.string.save_template),
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(UiSpacing.Gap)) {
                TemplateTypeSelector(type = type, onTypeChanged = { type = it })
                if (type == Template.Type.EXCLUSIVE) {
                    TextField(
                        colors = configTextFieldColors(),
                        value = packageName,
                        onValueChange = { packageName = it },
                        singleLine = true,
                        label = stringResource(R.string.package_name),
                        cornerRadius = 12.dp
                    )
                }
                TextField(
                    colors = configTextFieldColors(),
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = stringResource(R.string.name),
                    cornerRadius = 12.dp,
                )
                TextField(
                    colors = configTextFieldColors(),
                    value = description,
                    onValueChange = { description = it },
                    label = stringResource(R.string.description),
                    modifier = Modifier.height(150.dp),
                    cornerRadius = 12.dp
                )
            }
        },
        confirmButton = {
            ActionButton(onClick = {
                if (name.isBlank()) {
                    context.showToast(requiredMessage, Toast.LENGTH_SHORT)
                    return@ActionButton
                }
                val target = packageName.trim().takeIf { type == Template.Type.EXCLUSIVE }
                if (target != null && !target.matches(Regex("[A-Za-z][A-Za-z0-9_]*(?:[.][A-Za-z][A-Za-z0-9_]*)*"))) {
                    context.showToast(resources.getString(R.string.invalid_package_name))
                    return@ActionButton
                }
                prepareConfigForSave()
                LauncherState.updateTemplate(
                    template.copy(
                        name = name,
                        description = description,
                        type = type,
                        packageName = target,
                        configuration = moduleConfig.toTemplateJson(),
                        updateTime = System.currentTimeMillis(),
                    )
                )

                dialogState.value = false
                context.showToast(resources.getString(R.string.operation_successful))
                onSaved()
            }) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            ActionButton(onClick = {
                dialogState.value = false
            }) { Text(stringResource(R.string.cancel)) }
        }
    )
}
