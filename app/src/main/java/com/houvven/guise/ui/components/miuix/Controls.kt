package com.houvven.guise.ui.components.miuix

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowListPopup

internal val LocalTopBarRail = compositionLocalOf<GlassNavigationRailState?> { null }

internal object UiSpacing {
    val Page = GlassTopAppBarDefaults.HorizontalPadding
    val Gap = 12.dp
    val Content = 16.dp
    val Label = Page + Content
    val ActionGap = 8.dp
    val ActionIcon = 28.dp
}

@Composable
internal fun configTextFieldColors() = TextFieldDefaults.textFieldColors(
    backgroundColor = MiuixTheme.colorScheme.surfaceContainer,
    labelColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
)

internal fun Modifier.glassSheetScroll(
    scroll: ScrollState,
    insets: PaddingValues,
    progressiveBlur: Boolean,
): Modifier = if (progressiveBlur) {
    // Scroll the header inset with the content so the glass can sample it.
    verticalScroll(scroll).padding(insets)
} else {
    padding(insets).fadeUnderSheetHeader(scroll).verticalScroll(scroll)
}

// Keep a soft edge as a fallback on devices without the glass shader.
private fun Modifier.fadeUnderSheetHeader(scroll: ScrollState): Modifier =
    graphicsLayer {
        compositingStrategy = if (scroll.canScrollBackward) {
            CompositingStrategy.Offscreen
        } else {
            CompositingStrategy.Auto
        }
    }.drawWithCache {
        val height = minOf(scroll.value.toFloat(), 24.dp.toPx(), size.height)
        val fade = if (height > 0f) {
            Brush.verticalGradient(listOf(Color.Transparent, Color.Black), endY = height)
        } else null
        onDrawWithContent {
            drawContent()
            if (fade != null) {
                drawRect(fade, size = Size(size.width, height), blendMode = BlendMode.DstIn)
            }
        }
    }

@Composable
internal fun TopBarActions(content: @Composable RowScope.() -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(UiSpacing.ActionGap),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
internal fun GuiseTopBar(
    title: String,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    bottomContent: @Composable () -> Unit = {},
    contentModifier: Modifier = Modifier,
    expandable: Boolean = false,
    scrollBehavior: ScrollBehavior? = null,
    isContentScrolled: Boolean = LocalPageScrolled.current(),
    backdrop: Backdrop? = LocalPageBackdrop.current,
    titleAlpha: () -> Float = { 1f },
    backgroundAlpha: () -> Float = { 1f },
) {
    val rail = LocalTopBarRail.current
    GlassTopAppBar(
        title = title,
        expandable = expandable,
        scrollBehavior = scrollBehavior,
        isContentScrolled = isContentScrolled,
        backdrop = backdrop,
        progressiveBlur = backdrop != null,
        titleAlpha = titleAlpha,
        backgroundAlpha = backgroundAlpha,
        centerObstructionStart = if (rail != null && !rail.expanded && rail.collapsedWidth > 0.dp) {
            rail.collapsedStart
        } else Dp.Unspecified,
        navigationIcon = navigationIcon,
        actions = { TopBarActions(actions) },
        bottomContent = bottomContent,
        contentModifier = contentModifier,
    )
}

@Composable
internal fun TopBarButton(
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true,
    description: String? = null,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
) {
    val size = GlassTopAppBarDefaults.ButtonSize
    if (enabled) {
        GlassIconButton(onClick = onClick, modifier = modifier, size = size) {
            Icon(icon, description, Modifier.size(UiSpacing.ActionIcon).then(iconModifier))
        }
    } else {
        // GlassIconButton has no disabled state. Keep the slot but remove the click target.
        Box(modifier.size(size).semantics { disabled() }, contentAlignment = Alignment.Center) {
            Icon(icon, description, Modifier.size(UiSpacing.ActionIcon), tint = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.38f))
        }
    }
}

private val LocalDialogAction = compositionLocalOf<GlassDialogButtonRole?> { null }

@Composable
internal fun GuiseDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null,
    confirmButton: (@Composable () -> Unit)? = null,
    show: Boolean = true,
    largeScreen: Boolean? = null,
) {
    GlassDialog(
        show = show,
        largeScreen = largeScreen,
        backdrop = LocalSceneBackdrop.current,
        modifier = modifier,
        title = title,
        onDismissRequest = onDismissRequest,
    ) {
        CompositionLocalProvider(LocalDialogAction provides GlassDialogButtonRole.Normal) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(UiSpacing.Gap)) {
                icon?.let { Box(Modifier.align(Alignment.CenterHorizontally)) { it() } }
                text?.let { Box(Modifier.weight(1f, fill = false)) { it() } }
                if (dismissButton != null || confirmButton != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        dismissButton?.let { Box(Modifier.weight(1f), propagateMinConstraints = true) { it() } }
                        confirmButton?.let { confirm ->
                            Box(Modifier.weight(1f), propagateMinConstraints = true) {
                                CompositionLocalProvider(LocalDialogAction provides GlassDialogButtonRole.Primary) {
                                    confirm()
                                }
                            }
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
    val role = LocalDialogAction.current
    if (role != null) {
        GlassDialogButton(onClick = onClick, modifier = modifier, enabled = enabled, role = role, content = content)
    } else {
        Button(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
    }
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
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    BasicComponent(
        modifier = modifier,
        title = title,
        summary = summary,
        startAction = leadingContent,
        endActions = trailingContent?.let { end -> { end() } },
        onClick = onClick,
    )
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
