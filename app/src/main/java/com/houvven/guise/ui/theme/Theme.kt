package com.houvven.guise.ui.theme

import android.app.Activity
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.TextStyles
import top.yukonga.miuix.kmp.theme.ThemeController

// Match the title of Miuix BasicComponent in app-specific list and card rows.
internal val TextStyles.itemTitle: TextStyle
    get() = headline1.copy(fontWeight = FontWeight.Medium)

@Composable
fun GuiseTheme(
    content: @Composable () -> Unit,
) {
    val systemDark =
        (LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
    val darkMode = themeMode.value == ThemeMode.DARK ||
        (themeMode.value == ThemeMode.SYSTEM && systemDark)
    val monet = dynamicColor.value
    val seed = Color(customThemeColor.intValue)
    val controller = remember(seed, darkMode, monet) {
        ThemeController(
            colorSchemeMode = when {
                monet && darkMode -> ColorSchemeMode.MonetDark
                monet -> ColorSchemeMode.MonetLight
                darkMode -> ColorSchemeMode.Dark
                else -> ColorSchemeMode.Light
            },
            keyColor = if (monet) seed else null,
        )
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkMode
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkMode
        }
    }

    MiuixTheme(controller = controller, content = content)
}
