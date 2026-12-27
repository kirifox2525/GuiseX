package com.houvven.guise.ui.routing.launcher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.houvven.guise.R
import com.houvven.guise.ui.components.LocalSearchTopPadding
import com.houvven.guise.ui.components.miuix.GuiseTopBar
import com.houvven.guise.ui.components.miuix.LocalTopBarRail
import com.houvven.guise.ui.components.miuix.rememberSceneBackdrop
import com.houvven.guise.ui.routing.GuiseRoute
import com.houvven.guise.ui.routing.LocalNavigator
import com.houvven.guise.ui.routing.open
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.*
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.All
import top.yukonga.miuix.kmp.icon.symbol.AppSettings
import top.yukonga.miuix.kmp.icon.symbol.Custom
import top.yukonga.miuix.kmp.icon.symbol.Log1
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope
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

internal val LocalWideNavigation = compositionLocalOf { false }

internal class AboutRailMotion(initiallyAbout: Boolean) {
    private var awaitingRestoredEntry by mutableStateOf(initiallyAbout)
    private var aboutScope by mutableStateOf<NavTransitionScope?>(null)

    // About starts at depth -1 when it is outside the window and reaches 0 when it fills it.
    val revealedFraction: Float
        get() = aboutScope?.let { (-it.relativeDepth).coerceIn(0f, 1f) }
            ?: if (awaitingRestoredEntry) 0f else 1f

    val hasPresentedEntry: Boolean get() = aboutScope != null

    fun attach(scope: NavTransitionScope) {
        aboutScope = scope
        awaitingRestoredEntry = false
    }

    fun detach(scope: NavTransitionScope) {
        if (aboutScope === scope) aboutScope = null
    }
}

internal val LocalAboutRailMotion = staticCompositionLocalOf<AboutRailMotion?> { null }

private data class TabletPaneLayout(
    val rail: GlassNavigationRailState,
    val capsuleSearchPadding: Dp,
)

private val LocalTabletPaneLayout = staticCompositionLocalOf<TabletPaneLayout?> { null }

private fun GlassNavigationRailState.contentStartInset(): Dp =
    (GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) * progress

@Composable
internal fun TabletContentPane(content: @Composable () -> Unit) {
    val layout = LocalTabletPaneLayout.current
    if (layout == null) {
        content()
    } else {
        val progress = layout.rail.progress
        val gutter = layout.rail.contentStartInset()
        CompositionLocalProvider(
            LocalTopBarRail provides layout.rail,
            LocalSearchTopPadding provides layout.capsuleSearchPadding * (1f - progress),
        ) {
            // Keep each entry's layout unchanged while NavDisplay animates over it.
            Box(Modifier.fillMaxSize().padding(start = gutter).clipToBounds()) {
                content()
            }
        }
    }
}

internal class LauncherTabExit {
    var requestExit: ((afterExit: () -> Unit) -> Unit)? = null
}

internal val LocalLauncherTabExit = staticCompositionLocalOf<LauncherTabExit?> { null }
internal val LocalDockPadding = compositionLocalOf { 0.dp }

@Composable
internal fun LauncherTopBar(
    title: String,
    scrollBehavior: ScrollBehavior,
    actions: @Composable RowScope.() -> Unit = {},
    expandable: Boolean = true,
    bottomContent: @Composable () -> Unit = {},
    contentModifier: Modifier = Modifier,
) {
    val rail = LocalTopBarRail.current
    GuiseTopBar(
        title = title,
        contentModifier = contentModifier,
        scrollBehavior = scrollBehavior,
        expandable = rail == null && expandable,
        // The selected capsule tab already names the root page when the rail is collapsed.
        titleAlpha = { rail?.progress ?: 1f },
        actions = actions,
        bottomContent = bottomContent,
    )
}

internal fun useWideNavigation(width: Dp, height: Dp): Boolean =
    width >= 840.dp || (width >= 600.dp && height < width * 1.2f)

@Composable
internal fun LauncherShell(
    content: @Composable (PagerState, MutableState<Boolean>) -> Unit,
) {
    val navigator = LocalNavigator.current
    val pages = LauncherScreenType.entries
    val pager = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val rail = rememberGlassNavigationRailState()
    val aboutMotion = remember(navigator) { AboutRailMotion(navigator.backStack.lastOrNull() == GuiseRoute.About) }
    val backdrop = rememberSceneBackdrop()
    val editorExit = remember { LauncherTabExit() }
    val deploySearchExpanded = rememberSaveable { mutableStateOf(false) }
    val items = pages.map { GlassNavigationItem(icon = it.selectedIcon, label = it.label()) }

    fun showTab(index: Int) {
        deploySearchExpanded.value = false
        navigator.popUntil { it == GuiseRoute.Launcher }
        scope.launch { pager.animateScrollToPage(index) }
    }

    val select: (Int) -> Unit = { index ->
        when (navigator.backStack.lastOrNull()) {
            GuiseRoute.About -> Unit
            is GuiseRoute.AppDetails -> editorExit.requestExit?.invoke { showTab(index) }
            else -> showTab(index)
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
    ) {
        val wide = useWideNavigation(maxWidth, maxHeight)
        val route = navigator.backStack.lastOrNull()
        val searchInset = WindowInsets.statusBars.union(WindowInsets.displayCutout)
            .asPaddingValues().calculateTopPadding()
        val navigationInset = WindowInsets.systemBars.union(WindowInsets.displayCutout)
            .asPaddingValues().calculateTopPadding()
        val minTopInset = GlassNavigationRailDefaults.Margin - GlassNavigationRailDefaults.CollapsedTop
        val capsuleTopInset = (maxOf(minTopInset, navigationInset) - searchInset).coerceAtLeast(0.dp)
        // Only the wide search field goes below the capsule. Page actions share its row.
        val searchTopPadding = capsuleTopInset + GlassNavigationRailDefaults.CollapsedTop +
            GlassNavigationRailDefaults.CollapsedHeight + 4.dp
        val showTabletRail by remember(wide, aboutMotion) {
            derivedStateOf { wide && aboutMotion.revealedFraction > 0f }
        }
        CompositionLocalProvider(
            LocalWideNavigation provides wide,
            LocalTabletPaneLayout provides if (wide) TabletPaneLayout(rail, searchTopPadding) else null,
            LocalAboutRailMotion provides if (wide) aboutMotion else null,
            LocalDockPadding provides if (wide) 0.dp else 80.dp,
            LocalLauncherTabExit provides editorExit,
        ) {
            // Capture the pane under the glass, but keep the navigation itself outside NavDisplay.
            Box(
                Modifier.fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                    .background(MiuixTheme.colorScheme.surface)
                    .then(
                        if (wide) Modifier.clipToBounds().drawWithContent {
                            // A regular entry's parallax and scrim must never leak into the
                            // sidebar capture. About owns the whole window until its exit settles.
                            val start = rail.contentStartInset().toPx()
                            if (start <= 0f || route == GuiseRoute.About || aboutMotion.hasPresentedEntry) {
                                drawContent()
                            } else if (layoutDirection == LayoutDirection.Rtl) {
                                clipRect(right = (size.width - start).coerceAtLeast(0f)) {
                                    this@drawWithContent.drawContent()
                                }
                            } else {
                                clipRect(left = start.coerceAtMost(size.width)) {
                                    this@drawWithContent.drawContent()
                                }
                            }
                        } else Modifier,
                    ),
            ) {
                content(pager, deploySearchExpanded)
            }
        }
        if (showTabletRail) {
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            Box(
                Modifier.fillMaxSize()
                    .drawWithContent {
                        // The full-screen About entry slides over this chrome, not underneath it.
                        val exposed = aboutMotion.revealedFraction * size.width
                        if (exposed >= size.width) {
                            drawContent()
                        } else if (rtl) {
                            clipRect(left = size.width - exposed) { this@drawWithContent.drawContent() }
                        } else {
                            clipRect(right = exposed) { this@drawWithContent.drawContent() }
                        }
                    }
                    .graphicsLayer {
                        val revealed = aboutMotion.revealedFraction
                        // Follow the default covered page's quarter-width parallax.
                        val direction = if (rtl) 1f else -1f
                        translationX = direction * (1f - revealed) * size.width * 0.25f
                        alpha = revealed * revealed * (3f - 2f * revealed)
                    },
            ) {
                GlassNavigationRail(
                    items = items,
                    selectedIndex = pager.currentPage,
                    onSelect = select,
                    backdrop = backdrop,
                    state = rail,
                )
            }
        } else if (!wide) {
            AnimatedVisibility(
                visible = route == GuiseRoute.Launcher && !deploySearchExpanded.value,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                GlassNavigationBar(
                    items = items,
                    selectedIndex = pager.currentPage,
                    onSelect = select,
                    backdrop = backdrop,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                )
            }
        }
    }
}

@Composable
internal fun LauncherRoute(pager: PagerState, deploySearchExpanded: MutableState<Boolean>) {
    val navigator = LocalNavigator.current
    HorizontalPager(
        state = pager,
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = !deploySearchExpanded.value,
    ) { index ->
        when (LauncherScreenType.entries[index]) {
            LauncherScreenType.DEPLOY -> DeployScreen(
                searching = deploySearchExpanded.value,
                onSearchingChange = { deploySearchExpanded.value = it },
                onOpenConfig = { navigator.open(GuiseRoute.AppDetails(it.packageName, it.label)) },
            )
            LauncherScreenType.TEMPLATE -> TemplateScreen()
            LauncherScreenType.LOG -> LogScreen()
            LauncherScreenType.SETTINGS -> SettingScreen(onAbout = { navigator.open(GuiseRoute.About) })
        }
    }
}
