// Copyright 2026, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0

package com.houvven.guise.ui.components.miuix.effect

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.ui.graphics.luminance
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlin.math.floor

@Composable
internal fun Os3Background(
    wide: Boolean,
    modifier: Modifier = Modifier,
    bgModifier: Modifier = Modifier,
    alpha: () -> Float = { 1f },
    content: @Composable (BoxScope.() -> Unit),
) {
    val painter = remember {
        if (isRuntimeShaderSupported()) {
            runCatching { BgEffectPainter().also { it.runtimeShader } }.getOrNull()
        } else null
    }
    Box(modifier = modifier) {
        val surface = MiuixTheme.colorScheme.surface
        val deviceType = if (wide) DeviceType.PAD else DeviceType.PHONE
        val isDarkTheme = surface.luminance() < 0.5f
        val preset = BgEffectConfig.get(deviceType, isDarkTheme)
        if (painter == null) {
            Spacer(Modifier.fillMaxSize().then(bgModifier).staticBackground(preset, surface, alpha))
            content()
            return@Box
        }
        val dynamicBackground = LocalLifecycleOwner.current.lifecycle.currentStateAsState().value
            .isAtLeast(Lifecycle.State.RESUMED)

        val colorStage = remember { Animatable(0f) }

        LaunchedEffect(dynamicBackground, preset) {
            if (!dynamicBackground) return@LaunchedEffect
            val animatesColors = preset.colors1 !== preset.colors2 || preset.colors2 !== preset.colors3
            if (!animatesColors) return@LaunchedEffect

            var targetStage = floor(colorStage.value) + 1f
            while (isActive) {
                delay((preset.colorInterpPeriod * 500).toLong())
                colorStage.animateTo(
                    targetValue = targetStage,
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 35f),
                )
                targetStage += 1f
            }
        }

        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .then(bgModifier)
                .bgEffectDraw(
                    painter = painter,
                    preset = preset,
                    deviceType = deviceType,
                    isDarkTheme = isDarkTheme,
                    surface = surface,
                    effectBackground = true,
                    isFullSize = true,
                    playing = dynamicBackground,
                    colorStage = { colorStage.value },
                    alpha = alpha,
                ),
        )
        content()
    }
}

// Approximate the first frame with cached gradients, without a shader or animation loop.
private fun Modifier.staticBackground(
    preset: BgEffectConfig.Config,
    surface: Color,
    alpha: () -> Float,
) = drawWithCache {
    val colors = preset.colors1
    val points = preset.points
    val gradients = List(colors.size / 4) { i ->
        val c = i * 4
        val p = i * 3
        val color = Color(colors[c], colors[c + 1], colors[c + 2], colors[c + 3])
        Brush.radialGradient(
            colors = listOf(color, color.copy(alpha = 0f)),
            center = Offset(points[p] * size.width, points[p + 1] * size.height),
            radius = (size.maxDimension * 0.8f).coerceAtLeast(1f),
        )
    }
    onDrawBehind {
        drawRect(surface)
        val opacity = alpha().coerceIn(0f, 1f)
        if (opacity > 0f) gradients.forEach { drawRect(it, alpha = opacity) }
    }
}
