package com.houvven.guise.ui.theme

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.TextStyles
import top.yukonga.miuix.kmp.theme.ThemeController

// Correct the optical center of single-line Chinese labels without moving their hit targets.
@Composable
internal fun TextStyle.centeredLabel(lift: Float = 0.05f): TextStyle =
    if (LocalConfiguration.current.locales[0].language == "zh") {
        copy(baselineShift = BaselineShift(lift))
    } else this

// Keep Latin and CJK fallback fonts in the same line box, including single-line labels.
private val rowLineStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

internal val TextStyles.itemSummary: TextStyle
    get() = body2.copy(lineHeight = 1.42.em, lineHeightStyle = rowLineStyle)

internal val TextStyles.itemTitle: TextStyle
    get() = headline1.copy(fontWeight = FontWeight.Medium, lineHeight = 1.42.em, lineHeightStyle = rowLineStyle)

@Composable
internal fun useDarkColors(): Boolean = when (themeMode.value) {
    ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
}

@Composable
internal fun rememberGuiseController(darkMode: Boolean): ThemeController {
    val monet = dynamicColor.value
    val seed = customThemeColor.intValue.takeUnless { it == DEFAULT_THEME_COLOR }?.let { Color(it) }
    return remember(seed, darkMode, monet) {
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
}

@Composable
fun GuiseTheme(
    content: @Composable () -> Unit,
) {
    val darkMode = useDarkColors()
    val controller = rememberGuiseController(darkMode)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkMode
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkMode
        }
    }

    val styles = MiuixTheme.textStyles
    val chinese = LocalConfiguration.current.locales[0].language == "zh"
    val typography = remember(styles, chinese) {
        if (!chinese) styles else {
            // Shift glyphs relative to font ascent, not the control or its touch target.
            fun TextStyle.lift(amount: Float = 0.05f) = copy(baselineShift = BaselineShift(amount))
            styles.copy(
                main = styles.main.lift(),
                headline1 = styles.headline1.lift(),
                body1 = styles.body1.lift(0.07f),
                button = styles.button.lift(),
                footnote2 = styles.footnote2.lift(),
                subtitle = styles.subtitle.lift(),
                title1 = styles.title1.lift(0.11f),
                title3 = styles.title3.lift(0.075f),
            )
        }
    }
    MiuixTheme(controller = controller, textStyles = typography, content = content)
}
