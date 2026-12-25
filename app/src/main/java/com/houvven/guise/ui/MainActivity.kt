package com.houvven.guise.ui

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.houvven.guise.ui.components.miuix.GlassMenuHost
import com.houvven.guise.ui.routing.NavigationRoute
import com.houvven.guise.ui.theme.GuiseTheme
import com.houvven.guise.update.AppUpdateHost
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.theme.MiuixTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Android 12+ adds a platform splash exit animation after the first app frame.
        // Removing it immediately keeps the transition as short as the actual startup work.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }
        enableEdgeToEdge()
        setContent {
            GuiseTheme {
                Scaffold(
                    contentWindowInsets = WindowInsets(0),
                    snackbarHost = {
                        SnackbarHost(
                            state = GlobalSnackbarHost.state,
                            modifier = Modifier.padding(bottom = 80.dp),
                        )
                    }
                ) {
                    Surface(
                        color = MiuixTheme.colorScheme.surface,
                        modifier = Modifier.padding(
                            top = it.calculateTopPadding(), bottom = it.calculateBottomPadding()
                        )
                    ) {
                        Box {
                            GlassMenuHost { NavigationRoute() }
                            AppUpdateHost()
                        }
                    }
                }
            }
        }
    }
}
