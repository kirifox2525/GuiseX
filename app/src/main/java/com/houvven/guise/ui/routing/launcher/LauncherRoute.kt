package com.houvven.guise.ui.routing.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.houvven.guise.R
import com.houvven.guise.ui.components.miuix.TopBarActions
import com.houvven.guise.ui.components.miuix.rememberSceneBackdrop
import com.houvven.guise.ui.components.miuix.effect.Os3Background
import com.houvven.guise.ui.routing.LocalNavController
import com.houvven.guise.ui.routing.NavRoutingTypes
import com.houvven.guise.ui.routing.PREDICTIVE_BACK_BACKGROUND_MIN_SCALE
import com.houvven.guise.ui.routing.PREDICTIVE_BACK_BACKGROUND_OFFSET_DIVISOR
import com.houvven.guise.ui.routing.editor.DeployConfigEditScreen
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.*
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.All
import top.yukonga.miuix.kmp.icon.symbol.AppSettings
import top.yukonga.miuix.kmp.icon.symbol.Custom
import top.yukonga.miuix.kmp.icon.symbol.Log1
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class LauncherScreenType(
    val label: @Composable () -> String,
    val selectedIcon: ImageVector,
) {
    DEPLOY(
        { stringResource(id = R.string.action_deploy) },
        MiuixIcons.Symbol.All.toImageVector(),
    ),
    TEMPLATE(
        { stringResource(id = R.string.action_template) },
        MiuixIcons.Symbol.Custom.toImageVector(),
    ),
    LOG(
        { stringResource(id = R.string.action_log) },
        MiuixIcons.Symbol.Log1.toImageVector(),
    ),
    SETTINGS(
        { stringResource(id = R.string.action_setting) },
        MiuixIcons.Symbol.AppSettings.toImageVector(),
    )
}

internal val LocalRail = compositionLocalOf<GlassNavigationRailState?> { null }
internal val LocalDockPadding = compositionLocalOf { 0.dp }

@Composable
internal fun LauncherTopBar(
    title: String,
    scrollBehavior: ScrollBehavior,
    actions: @Composable RowScope.() -> Unit = {},
    expandable: Boolean = true,
    bottomContent: @Composable () -> Unit = {},
) {
    val rail = LocalRail.current
    GlassTopAppBar(
        title = title,
        scrollBehavior = scrollBehavior,
        expandable = rail == null && expandable,
        titleAlpha = { rail?.progress ?: 1f },
        centerObstructionStart = if (rail != null && !rail.expanded && rail.collapsedWidth > 0.dp) {
            rail.collapsedStart
        } else Dp.Unspecified,
        actions = { TopBarActions(actions) },
        bottomContent = bottomContent,
    )
}

internal fun useWideNavigation(width: Dp, height: Dp): Boolean =
    width >= 840.dp || (width >= 600.dp && height < width * 1.2f)

@Composable
private fun LauncherContent(onOpen: (String, String) -> Unit) {
    val pages = LauncherScreenType.entries
    val pager = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val rail = rememberGlassNavigationRailState()
    val backdrop = rememberSceneBackdrop()
    val items = pages.map { GlassNavigationItem(icon = it.selectedIcon, label = it.label()) }
    var aboutOpen by rememberSaveable { mutableStateOf(false) }
    val aboutScroll = rememberScrollState()
    val fadeDistance = with(LocalDensity.current) { 340.dp.toPx() }
    val select: (Int) -> Unit = { index ->
        aboutOpen = false
        scope.launch { pager.animateScrollToPage(index) }
    }

    BackHandler(enabled = aboutOpen) { aboutOpen = false }
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        val wide = useWideNavigation(maxWidth, maxHeight)
        val start = if (wide) {
            (GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) * rail.progress
        } else 0.dp
        CompositionLocalProvider(
            LocalRail provides if (wide) rail else null,
            LocalDockPadding provides if (wide) 0.dp else 80.dp,
        ) {
            Box(
                Modifier.fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                    .background(MiuixTheme.colorScheme.surface),
            ) {
                AnimatedContent(
                    targetState = aboutOpen,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                    label = "About pane",
                ) { showAbout ->
                    if (showAbout) {
                        Os3Background(
                            wide = wide,
                            modifier = Modifier.fillMaxSize(),
                            alpha = { 1f - (aboutScroll.value / fadeDistance).coerceIn(0f, 1f) },
                        ) {
                            AboutContent(
                                onBack = { aboutOpen = false },
                                scroll = aboutScroll,
                                modifier = Modifier.padding(start = start),
                            )
                        }
                    } else {
                        HorizontalPager(
                            state = pager,
                            modifier = Modifier.fillMaxSize().padding(start = start),
                        ) { index ->
                            when (pages[index]) {
                                LauncherScreenType.DEPLOY -> DeployScreen { onOpen(it.label, it.packageName) }
                                LauncherScreenType.TEMPLATE -> TemplateScreen()
                                LauncherScreenType.LOG -> LogScreen()
                                LauncherScreenType.SETTINGS -> SettingScreen(onAbout = {
                                    if (wide) {
                                        aboutOpen = true
                                        scope.launch { aboutScroll.scrollTo(0) }
                                    } else {
                                        LocalNavController.current.navigate(NavRoutingTypes.ABOUT.name) {
                                            launchSingleTop = true
                                        }
                                    }
                                })
                            }
                        }
                    }
                }
            }
        }
        if (wide) {
            GlassNavigationRail(
                items = items,
                selectedIndex = if (aboutOpen) -1 else pager.currentPage,
                onSelect = select,
                backdrop = backdrop,
                state = rail,
            )
        } else if (!aboutOpen) {
            GlassNavigationBar(
                items = items,
                selectedIndex = pager.currentPage,
                onSelect = select,
                backdrop = backdrop,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 24.dp),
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
