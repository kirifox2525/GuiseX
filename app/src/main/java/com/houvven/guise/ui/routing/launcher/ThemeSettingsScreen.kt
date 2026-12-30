package com.houvven.guise.ui.routing.launcher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.houvven.guise.R
import com.houvven.guise.ui.components.miuix.GuiseIcons
import com.houvven.guise.ui.components.miuix.GuisePageScaffold
import com.houvven.guise.ui.components.miuix.GuiseTopBar
import com.houvven.guise.ui.components.miuix.LocalSceneBackdrop
import com.houvven.guise.ui.components.miuix.TopBarButton
import com.houvven.guise.ui.components.miuix.UiSpacing
import com.houvven.guise.ui.theme.DEFAULT_THEME_COLOR
import com.houvven.guise.ui.theme.ThemeMode
import com.houvven.guise.ui.theme.barBlur
import com.houvven.guise.ui.theme.customThemeColor
import com.houvven.guise.ui.theme.dynamicColor
import com.houvven.guise.ui.theme.navigationBadges
import com.houvven.guise.ui.theme.predictiveBack
import com.houvven.guise.ui.theme.rememberGuiseController
import com.houvven.guise.ui.theme.setBarBlur
import com.houvven.guise.ui.theme.setCustomThemeColor
import com.houvven.guise.ui.theme.setDynamicColor
import com.houvven.guise.ui.theme.setNavigationBadges
import com.houvven.guise.ui.theme.setPredictiveBack
import com.houvven.guise.ui.theme.setThemeMode
import com.houvven.guise.ui.theme.themeMode
import com.houvven.guise.ui.theme.useDarkColors
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HsvHueSlider
import top.yukonga.miuix.kmp.basic.HsvSaturationSlider
import top.yukonga.miuix.kmp.basic.HsvValueSlider
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ThemeSettingsScreen(onBack: () -> Unit) {
    val showColorDialog = remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    val behavior = MiuixScrollBehavior()
    val dark = useDarkColors()
    val blurSupported = isRuntimeShaderSupported()
    GuisePageScaffold(
        isContentScrolled = { scroll.canScrollBackward },
        modifier = Modifier.nestedScroll(behavior.nestedScrollConnection),
        topBar = {
            GuiseTopBar(
                title = stringResource(R.string.settings_theme),
                navigationIcon = { TopBarButton(GuiseIcons.Back, onClick = onBack, description = stringResource(R.string.action_setting)) },
                expandable = true,
                scrollBehavior = behavior,
            )
        },
    ) { padding ->
        Column(Modifier.verticalScroll(scroll).padding(padding)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = UiSpacing.Page).padding(top = 8.dp, bottom = 12.dp).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ThemePreview(false, !dark, Modifier.weight(1f))
                ThemePreview(true, dark, Modifier.weight(1f))
            }
            val group = Modifier.padding(horizontal = UiSpacing.Page).fillMaxWidth()
            Card(group) {
                SwitchPreference(
                    title = stringResource(R.string.settings_theme_system),
                    checked = themeMode.value == ThemeMode.SYSTEM,
                    onCheckedChange = { follow ->
                        setThemeMode(if (follow) ThemeMode.SYSTEM else if (dark) ThemeMode.DARK else ThemeMode.LIGHT)
                    },
                )
                SwitchPreference(
                    title = stringResource(R.string.settings_dynamic_color),
                    checked = dynamicColor.value,
                    onCheckedChange = ::setDynamicColor,
                )
                AnimatedVisibility(visible = dynamicColor.value) {
                    Column {
                        val custom = customThemeColor.intValue != DEFAULT_THEME_COLOR
                        GlassDropdownPreference(
                            title = stringResource(R.string.settings_custom_theme_color),
                            items = listOf(stringResource(R.string.settings_theme_system), stringResource(R.string.theme_custom)),
                            selectedIndex = if (custom) 1 else 0,
                            onSelectedIndexChange = {
                                if (it == 0) setCustomThemeColor(DEFAULT_THEME_COLOR) else showColorDialog.value = true
                            },
                            backdrop = LocalSceneBackdrop.current,
                        )
                        if (custom) {
                            ArrowPreference(
                                title = stringResource(R.string.settings_choose_theme_color),
                                endActions = {
                                    Box(Modifier.size(24.dp).clip(CircleShape).background(Color(customThemeColor.intValue)))
                                },
                                onClick = { showColorDialog.value = true },
                            )
                        }
                    }
                }
            }
            SmallTitle(text = stringResource(R.string.theme_interface))
            Card(group) {
                SwitchPreference(
                    title = stringResource(R.string.theme_blur),
                    summary = stringResource(
                        if (blurSupported) R.string.theme_blur_summary else R.string.theme_blur_unsupported
                    ),
                    enabled = blurSupported,
                    checked = blurSupported && barBlur.value,
                    onCheckedChange = ::setBarBlur,
                )
            }
            SmallTitle(text = stringResource(R.string.theme_navigation))
            Card(group) {
                SwitchPreference(
                    title = stringResource(R.string.theme_badges),
                    summary = stringResource(R.string.theme_badges_summary),
                    checked = navigationBadges.value,
                    onCheckedChange = ::setNavigationBadges,
                )
                SwitchPreference(
                    title = stringResource(R.string.settings_predictive_back),
                    summary = stringResource(R.string.settings_predictive_back_summary),
                    checked = predictiveBack.value,
                    onCheckedChange = ::setPredictiveBack,
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    ThemeColorDialog(
        show = showColorDialog.value,
        initialColor = customThemeColor.intValue.takeIf { it != DEFAULT_THEME_COLOR }?.let { Color(it) }
            ?: MiuixTheme.colorScheme.primary,
        onDismiss = { showColorDialog.value = false },
        onConfirm = {
            setCustomThemeColor(it.toArgb())
            showColorDialog.value = false
        },
    )
}

@Composable
private fun ThemeColorDialog(
    show: Boolean,
    initialColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (Color) -> Unit,
) {
    fun hsv(color: Color) = FloatArray(3).also { android.graphics.Color.colorToHSV(color.toArgb(), it) }
    var channels by remember(initialColor) { mutableStateOf(hsv(initialColor)) }
    val (hue, saturation, value) = channels
    val color = Color.hsv(hue, saturation, value)
    val presets = listOf(
        Color(0xFF216DFF),
        Color(0xFF6750A4),
        Color(0xFF008577),
        Color(0xFF3F7D20),
        Color(0xFFC2410C),
        Color(0xFFB3261E),
    )
    GlassDialog(
        show = show,
        backdrop = LocalSceneBackdrop.current,
        onDismissRequest = onDismiss,
        onDismissFinished = { channels = hsv(initialColor) },
        title = stringResource(R.string.settings_choose_theme_color),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(color)
                        .border(1.dp, MiuixTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                )
                HsvHueSlider(hue, { channels = floatArrayOf(it, saturation, value) })
                HsvSaturationSlider(hue, saturation, { channels = floatArrayOf(hue, it, value) })
                HsvValueSlider(hue, saturation, value, { channels = floatArrayOf(hue, saturation, it) })
                Text("#${color.toArgb().toUInt().toString(16).takeLast(6).uppercase()}")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    presets.forEach { preset ->
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(preset)
                                .border(1.dp, MiuixTheme.colorScheme.outline, CircleShape)
                                .clickable { channels = hsv(preset) }
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassDialogButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.cancel), style = MiuixTheme.textStyles.button)
                }
                GlassDialogButton(
                    onClick = { onConfirm(color) },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Primary,
                ) {
                    Text(stringResource(R.string.confirm), style = MiuixTheme.textStyles.button)
                }
            }
        }
    }
}

@Composable
private fun ThemePreview(dark: Boolean, selected: Boolean, modifier: Modifier) {
    val scheme = MiuixTheme.colorScheme
    val palette = if (dynamicColor.value) rememberGuiseController(dark).currentColors() else null
    val wide = com.houvven.guise.ui.components.miuix.LocalTopBarRail.current != null
    val frame = RoundedCornerShape(26.dp)
    val gradient = remember { Brush.verticalGradient(listOf(Color(0xFF406EFF), Color(0xFF55B9FA))) }
    Column(
        modifier.clip(frame).selectable(selected, role = Role.RadioButton) {
            setThemeMode(if (dark) ThemeMode.DARK else ThemeMode.LIGHT)
        }.padding(bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(
            Modifier.fillMaxWidth().border(3.dp, if (selected) scheme.primary else Color.Transparent, frame)
                .padding(6.dp).aspectRatio(if (wide) 2f else 1f).clip(RoundedCornerShape(20.dp)),
        ) {
            if (palette == null) drawRect(gradient) else drawRect(palette.background)
            val width = size.width * if (wide) 0.7f else 1f
            val x = width / 680f
            val y = size.height / 680f
            val start = (size.width - width) / 2
            repeat(2) { index ->
                val panel = if (index == 0) palette?.secondaryContainerVariant else palette?.surfaceContainer
                val ink = if (index == 0) palette?.onSecondaryContainerVariant else palette?.onSurfaceContainer
                val top = (148 + index * 208) * y
                drawRoundRect(
                    panel ?: (if (dark) Color.Black else Color.White).copy(alpha = 0.2f),
                    Offset(start + 48 * x, top), Size(584 * x, 176 * y), CornerRadius(44 * y),
                )
                repeat(2) { line ->
                    drawRoundRect(
                        ink ?: if (dark) Color.White.copy(alpha = 0.35f) else Color(0x99285ABC),
                        Offset(start + 112 * x, top + (52 + line * 48) * y),
                        Size((if (line == 0) 460 else 312) * x, 24 * y), CornerRadius(12 * y),
                    )
                }
            }
        }
        Text(
            text = stringResource(if (dark) R.string.settings_theme_dark else R.string.settings_theme_light),
            modifier = Modifier.padding(top = 8.dp),
            style = MiuixTheme.textStyles.body2,
            color = if (selected) scheme.primary else scheme.onSurfaceVariantSummary,
        )
    }
}
