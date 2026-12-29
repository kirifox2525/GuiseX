package com.houvven.guise.ui.routing.launcher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.clipScrollableContainer
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.activity.compose.LocalActivity
import androidx.compose.ui.platform.LocalContext
import com.houvven.guise.ui.MainActivity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.houvven.guise.R
import com.houvven.guise.ui.LauncherIconController
import com.houvven.guise.ui.components.miuix.GuisePageScaffold
import com.houvven.guise.ui.components.miuix.LocalSceneBackdrop
import com.houvven.guise.ui.components.miuix.UiSpacing
import com.houvven.guise.ui.theme.ThemeMode
import com.houvven.guise.ui.theme.customThemeColor
import com.houvven.guise.ui.theme.dynamicColor
import com.houvven.guise.ui.theme.predictiveBack
import com.houvven.guise.ui.theme.setCustomThemeColor
import com.houvven.guise.ui.theme.setDynamicColor
import com.houvven.guise.ui.theme.setPredictiveBack
import com.houvven.guise.ui.theme.setThemeMode
import com.houvven.guise.ui.theme.themeMode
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
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
private fun AppLanguageSetting() {
    val activity = LocalActivity.current as? MainActivity ?: return
    val languages = listOf(
        "" to stringResource(R.string.settings_theme_system),
        "en" to "English",
        "zh" to "简体中文",
        "zh-TW" to "繁體中文（台灣）",
        "zh-HK" to "繁體中文（香港）",
        "ja" to "日本語",
        "ar" to "العربية",
    )
    val current = activity.appLanguage
    GlassDropdownPreference(
        title = stringResource(R.string.settings_app_language),
        items = languages.map { it.second },
        selectedIndex = languages.indexOfFirst { it.first == current }.coerceAtLeast(0),
        onSelectedIndexChange = { activity.changeLanguage(languages[it].first) },
        backdrop = LocalSceneBackdrop.current,
    )
}

@Composable
private fun ThemeModeSetting() {
    val modes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
    GlassDropdownPreference(
        title = stringResource(R.string.settings_app_style),
        summary = stringResource(R.string.settings_app_style_summary),
        items = listOf(
            stringResource(R.string.settings_theme_system),
            stringResource(R.string.settings_theme_light),
            stringResource(R.string.settings_theme_dark),
        ),
        selectedIndex = modes.indexOf(themeMode.value),
        onSelectedIndexChange = { setThemeMode(modes[it]) },
        backdrop = LocalSceneBackdrop.current,
    )
}

@Composable
internal fun SettingScreen(onLog: () -> Unit, onAbout: () -> Unit) {
    val context = LocalContext.current
    val showColorDialog = remember { mutableStateOf(false) }
    var launcherIconHidden by remember {
        mutableStateOf(LauncherIconController.isHidden(context))
    }

    @Composable
    fun content() {
        SmallTitle(text = stringResource(R.string.settings_appearance))
        Card(Modifier.padding(horizontal = UiSpacing.Page).fillMaxWidth()) {
            ThemeModeSetting()
            AppLanguageSetting()
            SwitchPreference(
                title = stringResource(R.string.settings_dynamic_color),
                summary = stringResource(R.string.settings_dynamic_color_summary),
                checked = dynamicColor.value,
                onCheckedChange = ::setDynamicColor,
            )
            AnimatedVisibility(visible = dynamicColor.value) {
                ArrowPreference(
                    title = stringResource(R.string.settings_custom_theme_color),
                    summary = stringResource(R.string.settings_custom_theme_color_summary),
                    endActions = {
                        Box(
                            Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(customThemeColor.intValue))
                                .border(1.dp, MiuixTheme.colorScheme.outline, CircleShape)
                        )
                    },
                    onClick = { showColorDialog.value = true },
                )
            }

            SwitchPreference(
                title = stringResource(R.string.settings_predictive_back),
                summary = stringResource(R.string.settings_predictive_back_summary),
                checked = predictiveBack.value,
                onCheckedChange = ::setPredictiveBack,
            )
            SwitchPreference(
                title = stringResource(R.string.settings_hide_launcher_icon),
                summary = stringResource(
                    R.string.settings_hide_launcher_icon_summary,
                    stringResource(R.string.app_name),
                ),
                checked = launcherIconHidden,
                onCheckedChange = { launcherIconHidden = LauncherIconController.setHidden(context, it) },
            )
        }

        SmallTitle(text = stringResource(R.string.settings_about))
        Card(Modifier.padding(horizontal = UiSpacing.Page).fillMaxWidth()) {
            ArrowPreference(
                title = stringResource(R.string.action_log),
                onClick = onLog,
            )
            ArrowPreference(
                title = stringResource(R.string.settings_about),
                onClick = onAbout,
            )
        }
    }

    val listState = rememberScrollState()
    val scrollBehavior = MiuixScrollBehavior()
    GuisePageScaffold(
        isContentScrolled = { listState.canScrollBackward },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LauncherTopBar(title = stringResource(R.string.action_setting), scrollBehavior = scrollBehavior)
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .verticalScroll(listState)
                .padding(top = padding.calculateTopPadding())
                .clipScrollableContainer(Orientation.Vertical),
        ) {
            content()
            Spacer(modifier = Modifier.height(20.dp + LocalDockPadding.current + padding.calculateBottomPadding()))
        }
    }

    ThemeColorDialog(
        show = showColorDialog.value,
        initialColor = Color(customThemeColor.intValue),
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
