package com.houvven.guise.ui.components.simplify

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.houvven.guise.ui.components.miuix.GuiseDialog

@Composable
fun NoBtnAlertDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit = {}
) {
    GuiseDialog(onDismissRequest, modifier, title, icon, text = content)
}
