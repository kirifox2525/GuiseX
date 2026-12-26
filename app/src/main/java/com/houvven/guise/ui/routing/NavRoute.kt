package com.houvven.guise.ui.routing

import android.annotation.SuppressLint
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.houvven.guise.db.Template
import com.houvven.guise.ui.routing.editor.AddTemplateScreen
import com.houvven.guise.ui.routing.editor.DeployConfigEditScreen
import com.houvven.guise.ui.routing.editor.EditTemplateScreen
import com.houvven.guise.ui.routing.launcher.AboutScreen
import com.houvven.guise.ui.routing.launcher.LauncherRoute
import com.houvven.guise.ui.routing.launcher.TemplateQrScannerScreen
import com.houvven.guise.ui.routing.template.EnableTemplateScreen
import com.houvven.guise.ui.theme.predictiveBack

@SuppressLint("StaticFieldLeak")
object LocalNavController {
    lateinit var current: NavHostController
}

@Composable
fun NavigationRoute() {
    val navController = rememberNavController()
    val activity = LocalActivity.current
    LocalNavController.current = navController
    fun NavGraphBuilder.defaultPage(
        route: String,
        arguments: List<NamedNavArgument> = emptyList(),
        content: @Composable (NavBackStackEntry) -> Unit,
    ) {
        composable(route, arguments = arguments) { entry ->
            // A regular Back press still works when the user turns preview off.
            BackHandler(enabled = !predictiveBack.value) {
                if (!navController.popBackStack()) activity?.finish()
            }
            content(entry)
        }
    }

    NavHost(
        navController = navController,
        startDestination = NavRoutingTypes.LAUNCHER.name,
    ) {
        defaultPage(NavRoutingTypes.LAUNCHER.name) { LauncherRoute() }

        defaultPage(
            route = "${NavRoutingTypes.DEPLOY_CONFIG.name}/{packageName}?appName={appName}",
            arguments = listOf(
                navArgument("packageName") { type = NavType.StringType },
                navArgument("appName") { type = NavType.StringType; nullable = true },
            ),
        ) { entry ->
            val args = requireNotNull(entry.arguments)
            val packageName = requireNotNull(args.getString("packageName"))
            DeployConfigEditScreen(
                name = args.getString("appName").takeUnless { it.isNullOrBlank() } ?: packageName,
                packageName = packageName,
                onExit = { navController.popBackStack() },
            )
        }

        defaultPage(NavRoutingTypes.ABOUT.name) {
            AboutScreen(onBack = { navController.popBackStack() })
        }

        defaultPage(NavRoutingTypes.ADD_TEMPLATE.name) { AddTemplateScreen() }

        defaultPage(NavRoutingTypes.SCAN_TEMPLATE_QR.name) { TemplateQrScannerScreen() }

        defaultPage(
            route = "${NavRoutingTypes.EDIT_TEMPLATE.name}/{template}",
            arguments = listOf(navArgument("template") { type = NavType.StringType })
        ) {
            val template = Template.deserialization(it.arguments!!.getString("template")!!)
            EditTemplateScreen(template)
        }

        defaultPage(
            route = "${NavRoutingTypes.ENABLE_TEMPLATE.name}/{template}",
            arguments = listOf(navArgument("template") { type = NavType.StringType })
        ) {
            val template = Template.deserialization(it.arguments!!.getString("template")!!)
            EnableTemplateScreen(template)
        }
    }
}


fun NavHostController.navigateWithTemplate(route: String, template: Template) {
    navigate("$route/${Uri.encode(template.serialization())}")
}
