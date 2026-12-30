package com.houvven.guise.ui.routing.launcher

import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.houvven.guise.R
import com.houvven.guise.constant.AppConfigKey
import com.houvven.guise.ui.components.LocalSearchTopPadding
import com.houvven.guise.ui.components.miuix.GuiseTopBar
import com.houvven.guise.ui.components.miuix.LocalTopBarRail
import com.houvven.guise.ui.components.miuix.rememberSceneBackdrop
import com.houvven.guise.ui.routing.GuiseRoute
import com.houvven.guise.ui.routing.LauncherState
import com.houvven.guise.ui.routing.LocalNavigator
import com.houvven.guise.ui.routing.open
import com.houvven.guise.ui.theme.barBlur
import com.houvven.guise.ui.theme.navigationBadges
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.*
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.All
import top.yukonga.miuix.kmp.icon.symbol.AppSettings
import top.yukonga.miuix.kmp.icon.symbol.Custom
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class LauncherScreenType(
    val label: @Composable () -> String,
    val selectedIcon: ImageVector,
) {
    HOME(
        { stringResource(id = R.string.action_home) },
        MiuixIcons.Symbol.HomeScreen.toImageVector(),
    ),
    DEPLOY(
        { stringResource(id = R.string.action_deploy) },
        MiuixIcons.Symbol.All.toImageVector(),
    ),
    TEMPLATE(
        { stringResource(id = R.string.action_template) },
        MiuixIcons.Symbol.Custom.toImageVector(),
    ),
    SETTINGS(
        { stringResource(id = R.string.action_setting) },
        MiuixIcons.Symbol.AppSettings.toImageVector(),
    )
}

internal val LocalWideNavigation = compositionLocalOf { false }

private data class TabletPaneLayout(
    val rail: GlassNavigationRailState,
    val capsuleSearchPadding: Dp,
)

private val LocalTabletPaneLayout = staticCompositionLocalOf<TabletPaneLayout?> { null }

private fun GlassNavigationRailState.contentStartInset(): Dp =
    (GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) * progress

@Composable
internal fun Modifier.tabletPaneInsets(): Modifier {
    val rail = LocalTopBarRail.current ?: return this
    return padding(start = rail.contentStartInset()).clipToBounds()
}

@Composable
internal fun TabletContentPane(insetContent: Boolean = true, content: @Composable () -> Unit) {
    val layout = LocalTabletPaneLayout.current
    if (layout == null) {
        content()
    } else {
        val progress = layout.rail.progress
        CompositionLocalProvider(
            LocalTopBarRail provides layout.rail,
            LocalSearchTopPadding provides layout.capsuleSearchPadding * (1f - progress),
        ) {
            // The surface travels under the rail; only the controls reserve its width.
            Box(
                Modifier.fillMaxSize()
                    .background(MiuixTheme.colorScheme.surface)
                    .then(if (insetContent) Modifier.tabletPaneInsets() else Modifier),
            ) {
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

// Android 12 can keep reporting the three-button inset after switching to gestures.
@Composable
private fun usesAndroid12Gestures(): Boolean {
    if (Build.VERSION.SDK_INT !in 31..32) return false
    val resolver = LocalContext.current.contentResolver
    val key = "navigation_mode"
    val gestures by produceState(false, resolver) {
        fun refresh() {
            value = try {
                Settings.Secure.getInt(resolver, key, -1) == 2
            } catch (_: SecurityException) {
                false
            }
        }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = refresh()
        }
        try {
            resolver.registerContentObserver(Settings.Secure.getUriFor(key), false, observer)
        } catch (_: SecurityException) {
            return@produceState
        }
        refresh()
        awaitDispose { resolver.unregisterContentObserver(observer) }
    }
    return gestures
}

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
    val rail = rememberGlassNavigationRailState(
        initialExpanded = remember { AppConfigKey.mmkv.decodeBool(AppConfigKey.NAV_RAIL_EXPANDED, true) },
    )
    val backdrop = if (barBlur.value) rememberSceneBackdrop() else null
    val editorExit = remember { LauncherTabExit() }
    val deploySearchExpanded = rememberSaveable { mutableStateOf(false) }
    val usage = if (navigationBadges.value) rememberUsage() else null
    val items = pages.map { page ->
        val count = when (page) {
            LauncherScreenType.DEPLOY -> usage?.apps
            LauncherScreenType.TEMPLATE -> usage?.templates
            else -> null
        } ?: 0
        GlassNavigationItem(
            icon = page.selectedIcon,
            label = page.label(),
            badge = if (count == 0) null else {
                { Badge(containerColor = Color(0xFF3478F6), contentColor = Color.White) { Text(count.toString()) } }
            },
        )
    }

    fun select(index: Int, instant: Boolean = false) {
        fun showTab() {
            deploySearchExpanded.value = false
            navigator.popUntil { it == GuiseRoute.Launcher }
            scope.launch {
                if (instant) pager.scrollToPage(index) else pager.animateScrollToPage(index)
            }
        }

        when (navigator.backStack.lastOrNull()) {
            is GuiseRoute.AppDetails -> editorExit.requestExit?.invoke { showTab() }
            else -> showTab()
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
    ) {
        val wide = useWideNavigation(maxWidth, maxHeight)
        val route = navigator.backStack.lastOrNull()
        val safeInsets = WindowInsets.systemBars.union(WindowInsets.captionBar).union(WindowInsets.displayCutout)
        val searchTopPadding = GlassNavigationRailDefaults.CollapsedTop +
            GlassNavigationRailDefaults.CollapsedHeight + 4.dp
        CompositionLocalProvider(
            LocalWideNavigation provides wide,
            LocalTabletPaneLayout provides if (wide) TabletPaneLayout(rail, searchTopPadding) else null,
            LocalDockPadding provides if (wide) 0.dp else 80.dp,
            LocalLauncherTabExit provides editorExit,
            LocalUsage provides usage,
        ) {
            // Capture the full transition, including the native scrim, behind the fixed glass.
            Box(
                Modifier.fillMaxSize()
                    .background(MiuixTheme.colorScheme.surface)
                    .then(if (wide) Modifier.clipToBounds() else Modifier)
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
            ) {
                content(pager, deploySearchExpanded)
            }
        }
        if (wide) {
            LaunchedEffect(rail.expanded) {
                AppConfigKey.mmkv.encode(AppConfigKey.NAV_RAIL_EXPANDED, rail.expanded)
            }
            GlassNavigationRail(
                modifier = Modifier.windowInsetsPadding(safeInsets),
                defaultWindowInsetsPadding = false,
                items = items,
                selectedIndex = pager.currentPage,
                onSelect = { select(it, instant = rail.expanded) },
                backdrop = backdrop,
                state = rail,
            )
        } else {
            AnimatedVisibility(
                visible = route == GuiseRoute.Launcher && !deploySearchExpanded.value,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                val buttons = WindowInsets.tappableElement.asPaddingValues().calculateBottomPadding()
                val staleInset = usesAndroid12Gestures() && buttons >= 48.dp
                val bottom = when {
                    staleInset -> WindowInsets(bottom = 24.dp).union(WindowInsets.displayCutout)
                        .union(WindowInsets.captionBar).only(WindowInsetsSides.Bottom)
                    buttons > 0.dp -> WindowInsets(bottom = 6.dp)
                    else -> WindowInsets(0)
                }
                GlassNavigationBar(
                    items = items,
                    selectedIndex = pager.currentPage,
                    onSelect = { select(it) },
                    backdrop = backdrop,
                    defaultWindowInsetsPadding = !staleInset,
                    modifier = Modifier.padding(horizontal = 24.dp)
                        .windowInsetsPadding(bottom)
                        .widthIn(max = 400.dp),
                )
            }
        }
    }
}

@Composable
internal fun LauncherRoute(pager: PagerState, deploySearchExpanded: MutableState<Boolean>) {
    val navigator = LocalNavigator.current
    // Keep group membership across detail navigation and pager item disposal.
    // A completed switch to another launcher tab ends this visit.
    var enabledSnapshot by rememberSaveable { mutableStateOf<List<String>?>(null) }
    LaunchedEffect(pager.settledPage) {
        if (pager.settledPage != LauncherScreenType.DEPLOY.ordinal) {
            enabledSnapshot = null
        } else if (enabledSnapshot == null) {
            val apps = snapshotFlow { LauncherState.apps.value }.first { it.isNotEmpty() }
            enabledSnapshot = apps.filter { it.isEnable }.map { it.packageName }
        }
    }
    HorizontalPager(
        state = pager,
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = !deploySearchExpanded.value,
    ) { index ->
        // Keep the pager full-width so moving pages pass beneath the glass rail.
        TabletContentPane {
            when (LauncherScreenType.entries[index]) {
                LauncherScreenType.HOME -> HomePage(
                    onLog = { navigator.open(GuiseRoute.Log) },
                    onAbout = { navigator.open(GuiseRoute.About) },
                )
                LauncherScreenType.DEPLOY -> DeployScreen(
                    enabledSnapshot = enabledSnapshot,
                    onRegroup = {
                        enabledSnapshot = LauncherState.apps.value.filter { it.isEnable }.map { it.packageName }
                    },
                    searching = deploySearchExpanded.value,
                    onSearchingChange = { deploySearchExpanded.value = it },
                    onOpenConfig = { navigator.open(GuiseRoute.AppDetails(it.packageName, it.label)) },
                )
                LauncherScreenType.TEMPLATE -> TemplateScreen()
                LauncherScreenType.SETTINGS -> SettingScreen(
                    onTheme = { navigator.open(GuiseRoute.ThemeSettings) },
                    onLog = { navigator.open(GuiseRoute.Log) },
                    onAbout = { navigator.open(GuiseRoute.About) },
                )
            }
        }
    }
}
