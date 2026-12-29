package com.houvven.guise.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import com.houvven.guise.constant.AppConfigKey
import com.houvven.guise.module.apps.AppSortTypes
import com.houvven.guise.ui.components.miuix.GlassActionMenu
import com.houvven.guise.ui.components.miuix.GuiseIcons
import java.text.Collator
import java.util.Locale
import top.yukonga.miuix.kmp.basic.DropdownItem
import com.houvven.guise.R
import com.houvven.guise.module.apps.AppInfo
import com.houvven.guise.ui.components.miuix.CheckOption
import com.houvven.guise.ui.components.miuix.UiSpacing
import com.houvven.guise.ui.theme.centeredLabel
import com.houvven.guise.ui.theme.itemSummary
import com.houvven.guise.ui.theme.itemTitle
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Next
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal data class AppGroups(val enabled: List<AppInfo>, val disabled: List<AppInfo>)

@Composable
internal fun InstalledAppList(
    apps: AppGroups,
    state: LazyListState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    itemContent: @Composable LazyItemScope.(AppInfo, RoundedCornerShape) -> Unit,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        state = state,
    ) {
        fun section(title: Int, rows: List<AppInfo>) {
            if (rows.isEmpty()) return
            // Keep the top anchor when the first non-empty section changes.
            val first = title == R.string.apps_enabled || apps.enabled.isEmpty()
            item(key = if (first) "heading:first" else "heading:second", contentType = "heading") {
                SmallTitle(
                    text = stringResource(title),
                    insideMargin = PaddingValues(horizontal = UiSpacing.Label, vertical = 8.dp),
                )
            }
            // Preserve per-app lazy composition even for large system app groups.
            itemsIndexed(rows, key = { _, app -> app.packageName }) { index, app ->
                val top = if (index == 0) 16.dp else 0.dp
                val bottom = if (index == rows.lastIndex) 16.dp else 0.dp
                itemContent(app, RoundedCornerShape(top, top, bottom, bottom))
            }
        }
        section(R.string.apps_enabled, apps.enabled)
        section(R.string.apps_disabled, apps.disabled)
    }
}

@Composable
internal fun InstalledAppCard(
    shape: RoundedCornerShape,
    appInfo: AppInfo,
    checked: Boolean,
    onClick: () -> Unit,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showNavigationArrow: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val typography = MiuixTheme.textStyles
    Card(
        modifier = modifier.padding(horizontal = UiSpacing.Page).fillMaxWidth().clip(shape),
        cornerRadius = 0.dp,
        showIndication = true,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.Content, vertical = UiSpacing.Gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(
                appInfo.packageName,
                modifier = Modifier.padding(end = UiSpacing.Gap).size(36.dp),
            )
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = appInfo.label,
                    style = typography.itemTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = appInfo.packageName,
                    style = typography.itemSummary,
                    color = colors.onSurfaceVariantSummary.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (appInfo.isSystemApp) {
                ListTypeTag(label = stringResource(R.string.app_type_system).uppercase())
            }
            CheckOption(checked = checked, onCheckedChange = onCheckedChange)
            if (showNavigationArrow) ListNavigationArrow()
        }
    }
}

@Composable
internal fun ListNavigationArrow() {
    Image(
        painter = rememberSymbolPainter(MiuixIcons.Symbol.Next, weight = SymbolWeights.Light),
        contentDescription = null,
        colorFilter = ColorFilter.tint(MiuixTheme.colorScheme.onSurfaceVariantActions),
        modifier = Modifier
            .padding(start = 8.dp)
            .size(10.dp, 16.dp)
            .wrapContentSize(unbounded = true)
            .size(12.dp, 32.dp)
            .scale(scaleX = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f, scaleY = 1f),
    )
}

@Composable
internal fun ListTypeTag(label: String, inlineTitle: Boolean = false) {
    val colors = MiuixTheme.colorScheme
    Text(
        text = label,
        modifier = Modifier
            .padding(start = if (inlineTitle) 6.dp else 0.dp, end = 8.dp)
            .background(colors.tertiaryContainer.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        color = colors.onTertiaryContainer.copy(alpha = 0.8f),
        style = MiuixTheme.textStyles.main.centeredLabel(),
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight(750),
        maxLines = 1,
        softWrap = false,
    )
}

internal enum class AppListSettings(prefix: String) {
    DEPLOY(""),
    TEMPLATE("template.");

    private val sortKey = prefix + AppConfigKey.APP_SORT_TYPE
    private val searchKey = prefix + AppConfigKey.APP_SEARCH_BY_PACKAGE_NAME
    private val systemKey = prefix + AppConfigKey.DISPLAY_SYSTEM_APP
    private val reverseKey = prefix + AppConfigKey.APP_REVERSE_SORT

    private val appSortType = mutableStateOf(
        AppConfigKey.mmkv.decodeString(sortKey, AppSortTypes.NAME.name).let { saved ->
            AppSortTypes.entries.firstOrNull { it.name == saved } ?: AppSortTypes.NAME
        }
    )
    private val searchByPackageName = mutableStateOf(AppConfigKey.mmkv.decodeBool(searchKey, false))
    private val displaySystemApp = mutableStateOf(AppConfigKey.mmkv.decodeBool(systemKey, false))
    private val reverseOrder = mutableStateOf(AppConfigKey.mmkv.decodeBool(reverseKey, false))

    @Composable
    fun OptionsMenu(description: String, onSortChanged: () -> Unit) {
        fun toggle(label: String, key: String, state: MutableState<Boolean>) =
            DropdownItem(text = label, selected = state.value, onClick = {
                state.value = !state.value
                if (key == systemKey || key == reverseKey) onSortChanged()
                AppConfigKey.mmkv.encode(key, state.value)
            })

        GlassActionMenu(
            icon = GuiseIcons.Options,
            description = description,
            collapseOnSelection = false,
            items = AppSortTypes.entries.map { sort ->
                DropdownItem(text = stringResource(sort.labelRes), selected = appSortType.value == sort, onClick = {
                    if (appSortType.value != sort) onSortChanged()
                    appSortType.value = sort
                    AppConfigKey.mmkv.encode(sortKey, sort.name)
                })
            },
            secondaryItems = listOf(
                toggle(stringResource(R.string.also_search_for_package), searchKey, searchByPackageName),
                toggle(stringResource(R.string.display_system_apps), systemKey, displaySystemApp),
                toggle(stringResource(R.string.apps_reverse_order), reverseKey, reverseOrder),
            ),
        )
    }

    fun orderedApps(
        apps: List<AppInfo>,
        prioritizedPackages: Set<String>,
        query: String,
    ): AppGroups {
        val filtered = apps.filter {
            (displaySystemApp.value || !it.isSystemApp) &&
                (query.isBlank() || it.label.contains(query, true) ||
                    (searchByPackageName.value && it.packageName.contains(query, true)))
        }
        val sorted = when (appSortType.value) {
            AppSortTypes.NAME -> {
                val collator = Collator.getInstance(Locale.CHINA)
                filtered.sortedWith(compareBy<AppInfo, String>(collator) { it.label })
            }
            AppSortTypes.PACKAGE_NAME -> filtered.sortedBy { it.packageName }
            AppSortTypes.INSTALL_TIME -> filtered.sortedBy { it.installTime }
            AppSortTypes.UPDATE_TIME -> filtered.sortedBy { it.updateTime }
        }
        val ordered = if (reverseOrder.value) sorted.asReversed() else sorted
        val (prioritized, remaining) = ordered.partition { it.packageName in prioritizedPackages }
        return AppGroups(prioritized, remaining)
    }
}
