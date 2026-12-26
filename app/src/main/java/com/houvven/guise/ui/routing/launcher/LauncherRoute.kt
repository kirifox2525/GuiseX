package com.houvven.guise.ui.routing.launcher

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.houvven.guise.R
import com.houvven.guise.ui.components.miuix.LocalPageBackdrop
import com.houvven.guise.ui.components.miuix.LocalPageScrolled
import com.houvven.guise.ui.components.miuix.TopBarActions
import com.houvven.guise.ui.components.miuix.rememberSceneBackdrop
import com.houvven.guise.ui.routing.LocalNavController
import com.houvven.guise.ui.routing.NavRoutingTypes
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
    val backdrop = LocalPageBackdrop.current
    GlassTopAppBar(
        title = title,
        scrollBehavior = scrollBehavior,
        // Nested-scroll offsets can reset independently of the items, especially on wide screens.
        isContentScrolled = LocalPageScrolled.current(),
        backdrop = backdrop,
        progressiveBlur = backdrop != null,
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
                    label = "About pane",
                ) { showAbout ->
                    if (showAbout) {
                        AboutScene(
                            wide = wide,
                            onBack = { aboutOpen = false },
                            scroll = aboutScroll,
                            contentModifier = Modifier.padding(start = start),
                        )
                    } else {
                        HorizontalPager(
                            state = pager,
                            modifier = Modifier.fillMaxSize(),
                        ) { index ->
                            // Move the rail gutter with the page. The pager clips at the window
                            // edge, so content can travel behind the stationary glass rail.
                            Box(Modifier.fillMaxSize().padding(start = start)) {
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
    LauncherContent { name, packageName ->
        LocalNavController.current.navigate(
            "${NavRoutingTypes.DEPLOY_CONFIG.name}/${Uri.encode(packageName)}?appName=${Uri.encode(name)}",
        ) {
            launchSingleTop = true
        }
    }
}
