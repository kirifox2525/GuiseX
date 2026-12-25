package com.houvven.guise.ui.routing.launcher

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.dp
import com.houvven.guise.R
import com.houvven.guise.ui.routing.PREDICTIVE_BACK_BACKGROUND_MIN_SCALE
import com.houvven.guise.ui.routing.PREDICTIVE_BACK_BACKGROUND_OFFSET_DIVISOR
import com.houvven.guise.ui.routing.editor.DeployConfigEditScreen
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.launch

private enum class LauncherScreenType(
    val label: @Composable () -> String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    DEPLOY(
        { stringResource(id = R.string.action_deploy) },
        Icons.Outlined.Sell,
        Icons.Rounded.Sell
    ),
    TEMPLATE(
        { stringResource(id = R.string.action_template) },
        Icons.Outlined.Layers,
        Icons.Rounded.Layers
    ),
    LOG(
        { stringResource(id = R.string.action_log) },
        Icons.Outlined.Description,
        Icons.Rounded.Description
    ),
    SETTINGS(
        { stringResource(id = R.string.action_setting) },
        Icons.Outlined.Settings,
        Icons.Rounded.Settings
    )
}

private enum class Placement { Bottom, Top, Side }

private val LocalPlacement = compositionLocalOf { Placement.Bottom }

@Composable
internal fun LauncherTopBar(
    title: String,
    scrollBehavior: ScrollBehavior,
    actions: @Composable RowScope.() -> Unit = {},
    expandable: Boolean = true,
    bottomContent: @Composable () -> Unit = {},
) {
    val placement = LocalPlacement.current
    if (placement == Placement.Bottom) {
        TopAppBar(
            title = title, scrollBehavior = scrollBehavior, actions = actions,
            expandable = expandable, bottomContent = bottomContent,
        )
    } else {
        SmallTopAppBar(
            title = if (placement == Placement.Top) "" else title,
            scrollBehavior = scrollBehavior, actions = actions,
            bottomContent = {
                Column {
                    Spacer(Modifier.height(12.dp))
                    bottomContent()
                }
            },
        )
    }
}

@Composable
private fun NavigationPanel(
    page: LauncherScreenType,
    onSelect: (LauncherScreenType) -> Unit,
    modifier: Modifier,
    expansion: Float = 0f,
    toggle: (() -> Unit)? = null,
) {
    val compact = toggle == null
    val colors = MiuixTheme.colorScheme
    val pages = LauncherScreenType.entries
    val index by animateFloatAsState(
        page.ordinal.toFloat(), spring(dampingRatio = 0.85f, stiffness = 540f), label = "Tab position",
    )
    val radius = lerp(32.dp, 24.dp, expansion)
    Surface(
        modifier = modifier,
        color = colors.surfaceContainer.copy(alpha = 0.97f),
        shape = RoundedCornerShape(radius),
        border = BorderStroke(1.dp, colors.onSurface.copy(alpha = 0.12f)),
        shadowElevation = 4.dp,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().selectableGroup()) {
            // Every item travels from a column in the dock to a row in the rail.
            // Derive its path from the same fraction as the panel, including on reversal.
            val inset = lerp(3.dp, 12.dp, expansion)
            val firstX = if (compact) inset else lerp(51.dp, 12.dp, expansion)
            val firstY = if (compact) inset else lerp(3.dp, 72.dp, expansion)
            val cellWidth = (maxWidth - firstX - inset) / pages.size
            val itemWidth = lerp(cellWidth, maxWidth - inset * 2, expansion)
            val itemHeight = if (compact) 56.dp else 48.dp
            fun bounds(position: Float) = Modifier
                .offset(
                    x = firstX + cellWidth * ((1f - expansion) * position),
                    y = firstY + itemHeight * (expansion * position),
                )
                .size(itemWidth, itemHeight)

            if (toggle != null) {
                IconButton(onClick = toggle, modifier = Modifier.offset(inset, inset).size(48.dp)) {
                    Icon(
                        Icons.Outlined.VerticalSplit,
                        stringResource(if (expansion > 0.5f) R.string.nav_to_top else R.string.nav_to_side),
                        Modifier.graphicsLayer { rotationZ = 90f * expansion },
                    )
                }
            }
            Box(bounds(index).background(colors.onSurface.copy(alpha = 0.12f), CircleShape))
            pages.forEach { tab ->
                val selected = tab == page
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    if (pressed) 0.91f else 1f, spring(0.68f, 580f), label = "Tab press",
                )
                Box(
                    bounds(tab.ordinal.toFloat()).clip(CircleShape)
                        .selectable(selected, interaction, indication = null, role = Role.Tab) { onSelect(tab) }
                        .graphicsLayer { scaleX = scale; scaleY = scale },
                    contentAlignment = Alignment.Center,
                ) {
                    val icon = if (selected) tab.selectedIcon else tab.icon
                    val label = tab.label()
                    if (compact) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(icon, null, Modifier.size(23.dp), colors.onSurface)
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MiuixTheme.textStyles.footnote1, color = colors.onSurface)
                        }
                    } else {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp * expansion),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.aligned(
                                androidx.compose.ui.BiasAlignment.Horizontal(-expansion),
                            ),
                        ) {
                            Box(Modifier.width(35.dp * expansion)) {
                                Icon(icon, null, Modifier.size(23.dp).graphicsLayer {
                                    alpha = expansion
                                    scaleX = expansion
                                    scaleY = expansion
                                }, colors.onSurface)
                            }
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MiuixTheme.textStyles.body1, color = colors.onSurface)
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun LauncherContent(onOpen: (String, String) -> Unit) {
    var page by rememberSaveable { mutableStateOf(LauncherScreenType.DEPLOY) }
    var preferSide by rememberSaveable { mutableStateOf(false) }
    val state = rememberSaveableStateHolder()
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        val placement = when {
            maxWidth < 760.dp || maxHeight < 360.dp -> Placement.Bottom
            preferSide -> Placement.Side
            else -> Placement.Top
        }
        val sideWidth = (maxWidth * 0.215f).coerceIn(200.dp, 288.dp)
        val expansion by animateFloatAsState(
            targetValue = if (placement == Placement.Side) 1f else 0f,
            animationSpec = tween(410, easing = CubicBezierEasing(0.18f, 0.76f, 0.22f, 1f)),
            label = "Navigation morph",
        )
        val start = (sideWidth + 12.dp) * expansion
        val bottom by animateDpAsState(
            if (placement == Placement.Bottom) 78.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            else 0.dp, tween(280), label = "Dock space",
        )
        val select: (LauncherScreenType) -> Unit = { page = it }
        val toggle = { preferSide = !preferSide }
        CompositionLocalProvider(LocalPlacement provides placement) {
            AnimatedContent(
                targetState = page,
                modifier = Modifier.fillMaxSize().padding(start = start, bottom = bottom).clipToBounds(),
                transitionSpec = {
                    val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    (slideInHorizontally(tween(205, easing = LinearOutSlowInEasing)) { direction * it / 32 } +
                        fadeIn(tween(135))) togetherWith
                        (slideOutHorizontally(tween(140)) { -direction * it / 44 } + fadeOut(tween(95)))
                },
                label = "Launcher page",
            ) { screen ->
                state.SaveableStateProvider(screen.name) {
                    when (screen) {
                        LauncherScreenType.DEPLOY -> DeployScreen { onOpen(it.label, it.packageName) }
                        LauncherScreenType.TEMPLATE -> TemplateScreen()
                        LauncherScreenType.LOG -> LogScreen()
                        LauncherScreenType.SETTINGS -> SettingScreen()
                    }
                }
            }
        }
        val barInsets = WindowInsets.safeDrawing.asPaddingValues()
        val top = barInsets.calculateTopPadding()
        val availableHeight = maxHeight - top - barInsets.calculateBottomPadding() - 12.dp
        val panelWidth = lerp(460.dp, sideWidth, expansion)
        val panelHeight = lerp(54.dp, availableHeight.coerceAtLeast(54.dp), expansion)
        val panelStart = lerp((maxWidth - 460.dp) / 2, 12.dp, expansion)
        androidx.compose.animation.AnimatedVisibility(
            placement != Placement.Bottom, Modifier.align(Alignment.TopStart),
            enter = fadeIn(), exit = fadeOut(),
        ) {
            NavigationPanel(
                page, select,
                Modifier.offset(x = panelStart, y = top).size(panelWidth, panelHeight),
                expansion = expansion, toggle = toggle,
            )
        }
        androidx.compose.animation.AnimatedVisibility(
            placement == Placement.Bottom, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(),
        ) {
            NavigationPanel(
                page, select,
                Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp)
                    .widthIn(max = 480.dp).fillMaxWidth().height(62.dp),
            )
        }
    }
}


@Composable
fun LauncherRoute() {
    var editorName by rememberSaveable { mutableStateOf<String?>(null) }
    var editorPackageName by rememberSaveable { mutableStateOf<String?>(null) }
    var editorBackProgress by remember { mutableFloatStateOf(0f) }
    var editorBackFromRight by remember { mutableStateOf(false) }

    val editorOpen = editorName != null && editorPackageName != null
    Box(
        Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
    ) {
        val scope = rememberCoroutineScope()
        val entry = remember(editorOpen) { Animatable(if (editorOpen) 0f else 1f) }
        LaunchedEffect(editorOpen) {
            if (editorOpen) {
                entry.animateTo(1f, tween(310, easing = LinearOutSlowInEasing))
            }
        }
        Box(
            Modifier.graphicsLayer {
                if (editorOpen) {
                    val progress = 1f - entry.value * (1f - editorBackProgress.coerceIn(0f, 1f))
                    val backgroundScale = PREDICTIVE_BACK_BACKGROUND_MIN_SCALE +
                        ((1f - PREDICTIVE_BACK_BACKGROUND_MIN_SCALE) * progress)
                    scaleX = backgroundScale
                    scaleY = backgroundScale
                    translationX = size.width *
                        (1f - progress) /
                        PREDICTIVE_BACK_BACKGROUND_OFFSET_DIVISOR *
                        if (editorBackFromRight) -1f else 1f
                }
            },
        ) {
            LauncherContent { name, packageName ->
                editorBackProgress = 0f
                editorBackFromRight = false
                editorName = name
                editorPackageName = packageName
            }
        }

        val openEditorName = editorName
        val openEditorPackageName = editorPackageName
        if (openEditorName != null && openEditorPackageName != null) {
            Box(Modifier.graphicsLayer {
                translationX = size.width * 0.22f * (1f - entry.value)
                alpha = entry.value
            }) {
                DeployConfigEditScreen(
                    name = openEditorName,
                    packageName = openEditorPackageName,
                    onExit = {
                        scope.launch {
                            // Predictive back has already moved the editor off screen.
                            if (editorBackProgress < 0.95f) entry.animateTo(0f, tween(220))
                            editorName = null
                            editorPackageName = null
                            editorBackProgress = 0f
                        }
                    },
                    onBackProgressChanged = { progress, fromRight ->
                        editorBackProgress = progress
                        editorBackFromRight = fromRight
                    },
                )
            }
        }
    }
}
