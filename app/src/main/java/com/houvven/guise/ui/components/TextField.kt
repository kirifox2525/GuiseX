package com.houvven.guise.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.houvven.guise.R
import com.houvven.guise.ui.components.miuix.UiSpacing
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.SearchBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SearchBox(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.search_placeholder),
    autoFocus: Boolean = false,
    onDismiss: (() -> Unit)? = null,
) {
    var focusedSearch by remember { mutableStateOf(autoFocus) }
    val collapse = {
        focusedSearch = false
        onDismiss?.invoke()
        Unit
    }
    SearchBar(
        modifier = modifier.fillMaxWidth(),
        expanded = focusedSearch || onDismiss != null,
        onExpandedChange = { if (it) focusedSearch = true else collapse() },
        inputField = {
            InputField(
                query = value,
                onQueryChange = onValueChange,
                onSearch = { focusedSearch = false },
                expanded = focusedSearch,
                onExpandedChange = { focusedSearch = it },
                label = label,
            )
        },
        outsideEndAction = {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .padding(end = UiSpacing.Page)
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable(role = Role.Button, onClick = collapse),
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.cancel),
                    color = MiuixTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
    ) {}
}
