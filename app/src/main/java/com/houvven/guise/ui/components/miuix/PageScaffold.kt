package com.houvven.guise.ui.components.miuix

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.houvven.guise.ui.theme.barBlur
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val LocalPageBackdrop = staticCompositionLocalOf<Backdrop?> { null }
internal val LocalPageScrolled = staticCompositionLocalOf<() -> Boolean> { { false } }

@Composable
internal fun GuisePageScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit,
    contentWindowInsets: WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
    containerColor: Color = MiuixTheme.colorScheme.surface,
    isContentScrolled: () -> Boolean = { false },
    content: @Composable (PaddingValues) -> Unit,
) {
    val backdrop = if (barBlur.value) rememberSceneBackdrop(containerColor) else null
    CompositionLocalProvider(
        LocalPageBackdrop provides backdrop,
        LocalPageScrolled provides isContentScrolled,
    ) {
        Scaffold(
            modifier = modifier,
            topBar = topBar,
            contentWindowInsets = contentWindowInsets,
            containerColor = containerColor,
        ) { insets ->
            // Only the page body is captured; bars and overlays never read their own pixels.
            Box(Modifier.fillMaxSize().then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)) {
                content(insets)
            }
        }
    }
}
