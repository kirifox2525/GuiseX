package com.houvven.guise.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.houvven.guise.R
import com.houvven.guise.ui.components.miuix.UiSpacing
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.SearchBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassSearchOverlay
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val LocalSearchTopPadding = compositionLocalOf { 0.dp }

@Composable
internal fun AppListSearchOverlay(
    expanded: Boolean,
    onDismiss: () -> Unit,
    scrollOffset: () -> Float,
    searchTopPadding: Dp = LocalSearchTopPadding.current,
    results: @Composable (query: String, padding: PaddingValues) -> Unit,
) {
    val topInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout)
    val barPadding = GlassSearchOverlayDefaults.VerticalPadding
    val resultGap = 6.dp
    var exitQuery by remember { mutableStateOf("") }
    GlassSearchOverlay(
        expanded = expanded,
        onDismissRequest = onDismiss,
        label = stringResource(android.R.string.search_go),
        topInsets = topInsets,
        searchTopPadding = { searchTopPadding },
        scrollMaterialThreshold = barPadding + resultGap,
        scrollOffset = scrollOffset,
    ) { text ->
        SideEffect { if (expanded) exitQuery = text }
        // Keep the last results visible until the overlay's exit animation ends.
        val query = if (expanded) text else exitQuery
        if (query.isNotBlank()) {
            results(
                query,
                PaddingValues(
                    top = topInsets.asPaddingValues().calculateTopPadding() +
                        searchTopPadding + GlassSearchOverlayDefaults.BarHeight + barPadding * 2 + resultGap,
                    bottom = UiSpacing.Gap,
                ),
            )
        }
    }
}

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
