package com.houvven.guise.ui.components.simplify

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.houvven.guise.ui.components.miuix.MenuEntry
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun SimplifyDropdownMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    MenuEntry({ Text(text) }, onClick, modifier, leadingIcon, trailingIcon, enabled)
}
