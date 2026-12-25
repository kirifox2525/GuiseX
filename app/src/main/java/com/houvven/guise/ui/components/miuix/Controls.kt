package com.houvven.guise.ui.components.miuix

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog
import top.yukonga.miuix.kmp.window.WindowListPopup

private val LocalConfirmAction = compositionLocalOf { false }

@Composable
internal fun GuiseDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null,
    confirmButton: (@Composable () -> Unit)? = null,
) {
    WindowDialog(show = true, modifier = modifier, onDismissRequest = onDismissRequest) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            icon?.let { Box(Modifier.align(Alignment.CenterHorizontally)) { it() } }
            title?.let { Box(Modifier.align(Alignment.CenterHorizontally)) { it() } }
            text?.let { Box(Modifier.weight(1f, fill = false)) { it() } }
            if (dismissButton != null || confirmButton != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    dismissButton?.let { Box(Modifier.weight(1f)) { it() } }
                    confirmButton?.let { confirm ->
                        Box(Modifier.weight(1f)) {
                            CompositionLocalProvider(LocalConfirmAction provides true) { confirm() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = if (LocalConfirmAction.current) ButtonDefaults.buttonColorsPrimary()
                 else ButtonDefaults.buttonColors(),
        content = content,
    )
}

@Composable
internal fun FilterOption(
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        minWidth = 0.dp,
        minHeight = 36.dp,
        insideMargin = PaddingValues(horizontal = 12.dp),
        colors = if (selected) ButtonDefaults.buttonColorsPrimary() else ButtonDefaults.buttonColors(),
    ) { label() }
}

@Composable
internal fun CheckOption(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Checkbox(
        state = ToggleableState(checked),
        onClick = onCheckedChange?.let { change -> { change(!checked) } },
        modifier = modifier,
    )
}

@Composable
internal fun PreferenceRow(
    headlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    supportingContent: (@Composable () -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    BasicComponent(
        modifier = modifier,
        startAction = leadingContent,
        endActions = trailingContent?.let { end -> { end() } },
    ) {
        headlineContent()
        supportingContent?.let {
            CompositionLocalProvider(LocalContentColor provides MiuixTheme.colorScheme.onSurfaceVariantSummary) { it() }
        }
    }
}

@Composable
internal fun MenuEntry(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    BasicComponent(
        modifier = modifier,
        onClick = onClick,
        enabled = enabled,
        startAction = leadingIcon,
        endActions = trailingIcon?.let { end -> { end() } },
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    ) { text() }
}

@Composable
internal fun GuiseMenu(
    show: Boolean,
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    WindowListPopup(show = show, onDismissRequest = onDismissRequest) {
        ListPopupColumn(content = content)
    }
}
