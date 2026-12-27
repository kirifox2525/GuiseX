package com.houvven.guise.ui.routing

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.houvven.guise.ui.routing.editor.AddTemplateScreen
import com.houvven.guise.ui.routing.editor.DeployConfigEditScreen
import com.houvven.guise.ui.routing.editor.EditTemplateScreen
import com.houvven.guise.ui.routing.launcher.AboutScreen
import com.houvven.guise.ui.routing.launcher.LauncherRoute
import com.houvven.guise.ui.routing.launcher.LauncherShell
import com.houvven.guise.ui.routing.launcher.LocalAboutRailMotion
import com.houvven.guise.ui.routing.launcher.TabletContentPane
import com.houvven.guise.ui.routing.launcher.TemplateQrScannerScreen
import com.houvven.guise.ui.routing.template.EnableTemplateScreen
import com.houvven.guise.ui.theme.predictiveBack
import top.yukonga.miuix.kmp.nav.core.NavController
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavController
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius

internal val LocalNavigator = staticCompositionLocalOf<NavController> {
    error("No navigation controller")
}

internal fun NavController.open(route: GuiseRoute) {
    if (route !in backStack) push(route)
}

// Use the entry's dispatcher so covered pages cannot consume a back gesture.
@Composable
internal fun EntryBackHandler(enabled: Boolean, onBack: () -> Unit) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = enabled,
        onBackCompleted = onBack,
    )
}

@Composable
private fun DetailEntry(onBack: () -> Unit, fullScreen: Boolean = false, content: @Composable () -> Unit) {
    // When preview is disabled, consume Back only on completion. An editor can still
    // override this handler with its own unsaved-change confirmation.
    EntryBackHandler(enabled = !predictiveBack.value, onBack = onBack)
    if (fullScreen) content() else TabletContentPane(content)
}

@Composable
private fun AboutEntry(onBack: () -> Unit) {
    LocalAboutRailMotion.current?.let { motion ->
        val scope = LocalNavTransitionScope.current
        DisposableEffect(motion, scope) {
            motion.attach(scope)
            onDispose { motion.detach(scope) }
        }
    }
    DetailEntry(onBack, fullScreen = true) { AboutScreen(onBack = onBack) }
}

@Composable
fun NavigationRoute() {
    val navigator = rememberNavController<GuiseRoute>(GuiseRoute.Launcher)
    val pop: () -> Unit = { navigator.pop() }

    CompositionLocalProvider(LocalNavigator provides navigator) {
        LauncherShell { pager, deploySearchExpanded ->
            // Don't override the transition: the display owns push, pop, and predictive back.
            NavDisplay(
                navController = navigator,
                modifier = Modifier.fillMaxSize(),
                effects = NavDisplayEffects(cornerClipRadius = rememberNavSystemCornerRadius()),
            ) {
                entry<GuiseRoute.Launcher> {
                    TabletContentPane { LauncherRoute(pager, deploySearchExpanded) }
                }
                entry<GuiseRoute.About> { AboutEntry(pop) }
                entry<GuiseRoute.AppDetails> { route ->
                    DetailEntry(pop) {
                        DeployConfigEditScreen(
                            name = route.appName.ifBlank { route.packageName },
                            packageName = route.packageName,
                            onExit = pop,
                        )
                    }
                }
                entry<GuiseRoute.AddTemplate> { DetailEntry(pop) { AddTemplateScreen() } }
                entry<GuiseRoute.ScanTemplateQr> { DetailEntry(pop) { TemplateQrScannerScreen() } }
                entry<GuiseRoute.EditTemplate> { route ->
                    DetailEntry(pop) { EditTemplateScreen(route.template) }
                }
                entry<GuiseRoute.EnableTemplate> { route ->
                    DetailEntry(pop) { EnableTemplateScreen(route.template) }
                }
            }
        }
    }
}
