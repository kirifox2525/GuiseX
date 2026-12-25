package com.houvven.guise.ui.routing.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.List
import androidx.compose.material.icons.twotone.Casino
import androidx.compose.material.icons.twotone.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.houvven.guise.R
import com.houvven.guise.ui.components.miuix.UiSpacing
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val FieldActionButtonSize = 32.dp
private val FieldActionIconSize = 22.dp
private val FieldActionsWidth = FieldActionButtonSize * 3

@Composable
internal fun Title(
    text: String,
    supportingText: String? = null,
) {
    ConfigItem(supportingText, bottom = if (supportingText == null) 0.dp else UiSpacing.Gap) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = UiSpacing.Label, vertical = 8.dp),
            style = MiuixTheme.textStyles.subtitle,
            color = MiuixTheme.colorScheme.primary,
        )
    }
}
/**
 * 自定义容器 默认为水平排列
 */
@Composable
internal fun Container(content: @Composable RowScope.() -> Unit) {
    Card(
        modifier = Modifier
            .padding(horizontal = UiSpacing.Page)
            .fillMaxWidth(),
        cornerRadius = 16.dp
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = UiSpacing.Content, vertical = UiSpacing.Gap)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            content()
        }
    }
}

@Composable
internal fun ContainerSwitch(
    state: MutableState<Boolean>,
    label: String,
    supportingText: String? = null,
) {
    ConfigItem(supportingText) {
        Container {
            Text(
                text = label,
                modifier = Modifier.weight(1f).padding(end = UiSpacing.Gap),
                fontSize = 16.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Switch(checked = state.value, onCheckedChange = { state.value = it })
        }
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
                style = MiuixTheme.textStyles.footnote1,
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
        modifier = Modifier.width(FieldActionsWidth),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End,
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
    trailingIcon: @Composable () -> Unit = {},
) {
    val modifier = Modifier
        .padding(horizontal = UiSpacing.Page)
        .fillMaxWidth()
    ConfigItem(supportingText) {
        TextField(
            value = state.value,
            onValueChange = { state.value = if (validate(it)) it else state.value },
            modifier = modifier,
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
    ) {
        FieldActions {
            if (state.value.isNotBlank()) FieldIconButton(
                Icons.TwoTone.Delete,
                stringResource(R.string.delete),
                tint = MiuixTheme.colorScheme.primary,
            ) {
                state.value = ""
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun OperateInputBox(
    state: MutableState<String>,
    label: String,
    supportingText: String? = null,
    showOperateIcon: Boolean = true,
    validate: (String) -> Boolean = { true },
    operateIcon: ImageVector = Icons.AutoMirrored.TwoTone.List,
    operateContentDescription: String = stringResource(R.string.choose_preset),
    secondaryAction: InputFieldAction? = null,
    clickable: () -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val initialValue = remember(state) { state.value }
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

    BasicInputBox(state, label, supportingText, validate) {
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
                    Icons.TwoTone.Delete,
                    stringResource(R.string.delete),
                    tint = MiuixTheme.colorScheme.primary,
                ) {
                    state.value = ""
                }
            }
        }
    }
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
        operateIcon = Icons.TwoTone.Casino,
        operateContentDescription = stringResource(R.string.one_click_random),
        clickable = { state.value = randomGenerator() }
    )
}

internal data class InputFieldAction(
    val icon: ImageVector,
    val contentDescription: String,
    val onClick: () -> Unit,
)
