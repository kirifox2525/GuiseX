package com.houvven.guise.ui.routing.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.houvven.guise.R
import com.houvven.guise.module.ktx.showToast
import com.houvven.guise.ui.components.miuix.GuiseIcons
import com.houvven.guise.ui.components.miuix.TopBarButton
import com.houvven.guise.ui.components.miuix.UiSpacing
import com.houvven.guise.ui.components.miuix.configTextFieldColors
import com.houvven.guise.ui.theme.itemSummary
import com.houvven.guise.ui.theme.itemTitle
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val FieldActionButtonSize = 44.dp
private val FieldActionIconSize = 20.dp

@Composable
internal fun Title(
    text: String,
    supportingText: String? = null,
) {
    ConfigItem(supportingText, bottom = if (supportingText == null) 0.dp else UiSpacing.Gap) {
        SmallTitle(
            text = text,
            insideMargin = PaddingValues(horizontal = UiSpacing.Label, vertical = 8.dp),
        )
    }
}

@Composable
internal fun SwitchGroup(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.Page).padding(bottom = UiSpacing.Gap),
        cornerRadius = 16.dp,
    ) {
        Column { content() }
    }
}

@Composable
internal fun ContainerSwitch(
    state: MutableState<Boolean>,
    label: String,
    supportingText: String? = null,
) {
    ConfigItem(supportingText) {
        Card(modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.Page), cornerRadius = 16.dp) {
            SwitchRow(state, label)
        }
    }
}

@Composable
internal fun SwitchRow(state: MutableState<Boolean>, label: String, summary: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.Content, vertical = UiSpacing.Gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = UiSpacing.Gap)) {
            Text(
                text = label,
                style = MiuixTheme.textStyles.itemTitle,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            if (summary != null) {
                Text(
                    text = summary,
                    modifier = Modifier.padding(top = 2.dp),
                    style = MiuixTheme.textStyles.itemSummary,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        Switch(checked = state.value, onCheckedChange = { state.value = it })
    }
}

@Composable
private fun ConfigItem(
    supportingText: String?,
    bottom: Dp = UiSpacing.Gap,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = bottom)) {
        content()
        supportingText?.let { text ->
            Text(
                text = text,
                modifier = Modifier.padding(start = UiSpacing.Label, top = 4.dp, end = UiSpacing.Label),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun FieldIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = MiuixTheme.colorScheme.primary,
    clickable: () -> Unit,
) {
    IconButton(onClick = clickable, modifier = Modifier.size(FieldActionButtonSize)) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(FieldActionIconSize),
            tint = tint,
        )
    }
}

@Composable
private fun FieldActions(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier.padding(start = 4.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        content()
    }
}

@Composable
private fun BasicInputBox(
    state: MutableState<String>,
    label: String,
    supportingText: String? = null,
    validate: (String) -> Boolean = { true },
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    ConfigItem(supportingText) {
        TextField(
            value = state.value,
            onValueChange = { state.value = if (validate(it)) it else state.value },
            modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.Page),
            colors = configTextFieldColors(),
            cornerRadius = 16.dp,
            singleLine = true,
            label = label,
            trailingIcon = trailingIcon,
        )
    }
}

@Composable
internal fun InputBox(
    state: MutableState<String>,
    label: String,
    supportingText: String? = null,
    validate: (String) -> Boolean = { true },
) {
    BasicInputBox(
        state = state,
        label = label,
        supportingText = supportingText,
        validate = validate,
        trailingIcon = if (state.value.isNotBlank()) {
            {
                FieldActions {
                    FieldIconButton(GuiseIcons.Close, stringResource(R.string.clear)) {
                        state.value = ""
                    }
                }
            }
        } else null,
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun OperateInputBox(
    state: MutableState<String>,
    label: String,
    supportingText: String? = null,
    showOperateIcon: Boolean = true,
    validate: (String) -> Boolean = { true },
    operateIcon: ImageVector = GuiseIcons.Presets,
    operateContentDescription: String = stringResource(R.string.choose_preset),
    secondaryAction: InputFieldAction? = null,
    clickable: () -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val initialValue = rememberSaveable(state) { state.value }
    val hasConfiguredValueOrChange = state.value.isNotBlank() || state.value != initialValue
    val operateIconTint = if (hasConfiguredValueOrChange) {
        MiuixTheme.colorScheme.primary
    } else {
        MiuixTheme.colorScheme.onSurfaceVariantSummary
    }

    fun runAction(action: () -> Unit) {
        focusManager.clearFocus()
        keyboardController?.hide()
        action()
    }

    val hasActions = showOperateIcon || secondaryAction != null || state.value.isNotBlank()
    val actions: (@Composable () -> Unit)? = if (hasActions) { {
        FieldActions {
            if (showOperateIcon) {
                FieldIconButton(
                    operateIcon,
                    operateContentDescription,
                    tint = operateIconTint,
                    clickable = { runAction(clickable) },
                )
            }
            secondaryAction?.let { action ->
                FieldIconButton(
                    action.icon,
                    action.contentDescription,
                    tint = operateIconTint,
                    clickable = { runAction(action.onClick) },
                )
            }
            if (state.value.isNotBlank()) {
                FieldIconButton(
                    GuiseIcons.Close,
                    stringResource(R.string.clear),
                    tint = MiuixTheme.colorScheme.primary,
                ) {
                    state.value = ""
                }
            }
        }
    } } else null
    BasicInputBox(state, label, supportingText, validate, trailingIcon = actions)
}

@Composable
internal fun RandomInputBox(
    state: MutableState<String>,
    label: String,
    supportingText: String? = null,
    validate: (String) -> Boolean = { true },
    randomGenerator: () -> String,
) {
    OperateInputBox(
        state = state,
        label = label,
        supportingText = supportingText,
        validate = validate,
        operateIcon = GuiseIcons.Randomize,
        operateContentDescription = stringResource(R.string.one_click_random),
        clickable = { state.value = randomGenerator() }
    )
}

internal data class InputFieldAction(
    val icon: ImageVector,
    val contentDescription: String,
    val onClick: () -> Unit,
)

@Composable
internal fun ClearParametersButton(clear: () -> Unit) {
    val resources = LocalResources.current
    val context = LocalContext.current
    TopBarButton(GuiseIcons.Delete, description = stringResource(R.string.clear), onClick = {
        clear()
        context.showToast(resources.getString(R.string.parameters_cleared))
    })
}
