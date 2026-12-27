package com.houvven.guise.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.houvven.guise.R
import com.houvven.guise.module.apps.AppInfo
import com.houvven.guise.ui.components.miuix.CheckOption
import com.houvven.guise.ui.components.miuix.UiSpacing
import com.houvven.guise.ui.theme.itemTitle
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun InstalledAppList(
    apps: List<AppInfo>,
    state: LazyListState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    itemContent: @Composable LazyItemScope.(AppInfo) -> Unit,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        state = state,
        verticalArrangement = Arrangement.spacedBy(UiSpacing.Gap),
    ) {
        items(apps, key = AppInfo::packageName, itemContent = itemContent)
    }
}

@Composable
internal fun InstalledAppCard(
    appInfo: AppInfo,
    checked: Boolean,
    onClick: () -> Unit,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    highlightChecked: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val typography = MiuixTheme.textStyles
    Card(
        modifier = modifier.padding(horizontal = UiSpacing.Page).fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.defaultColors(
            color = if (checked && highlightChecked) colors.primaryContainer else colors.surfaceContainer,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.Content, vertical = UiSpacing.Gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(
                appInfo.packageName,
                modifier = Modifier.padding(end = UiSpacing.Gap).size(36.dp),
            )
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = appInfo.label,
                        modifier = Modifier.weight(1f),
                        style = typography.itemTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            if (appInfo.isSystemApp) R.string.app_type_system else R.string.app_type_user,
                        ),
                        modifier = Modifier.padding(start = 6.dp, end = 4.dp),
                        style = typography.footnote2,
                        color = colors.onSurfaceVariantSummary.copy(alpha = 0.45f),
                        maxLines = 1,
                    )
                }
                Text(
                    text = appInfo.packageName,
                    style = typography.body2,
                    color = colors.onSurfaceVariantSummary.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            CheckOption(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
