package com.houvven.guise.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.ManageSearch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.houvven.guise.ui.components.simplify.SimplifyIcon
import top.yukonga.miuix.kmp.basic.Surface
import com.houvven.guise.ui.components.miuix.UiSpacing
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SearchBox(value: String, onValueChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MiuixTheme.textStyles.button,
    ) {
        Surface(
            shape = RoundedCornerShape(25.dp),
            shadowElevation = 3.dp,
            color = MiuixTheme.colorScheme.background,
            modifier = Modifier
                .padding(horizontal = UiSpacing.Page, vertical = 6.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = UiSpacing.Content, vertical = UiSpacing.Gap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SimplifyIcon(
                    Icons.AutoMirrored.TwoTone.ManageSearch,
                    tint = MiuixTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                it()
            }
        }
    }
}
