package com.houvven.guise.ui.routing.launcher

import androidx.compose.foundation.clipScrollableContainer
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference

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
internal fun SettingScreen(onTheme: () -> Unit, onLog: () -> Unit, onAbout: () -> Unit) {
    val context = LocalContext.current
    var launcherIconHidden by remember {
        mutableStateOf(LauncherIconController.isHidden(context))
    }

    @Composable
    fun content() {
        SmallTitle(text = stringResource(R.string.settings_appearance))
        Card(Modifier.padding(horizontal = UiSpacing.Page).fillMaxWidth()) {
            AppLanguageSetting()
            ArrowPreference(
                title = stringResource(R.string.settings_theme),
                onClick = onTheme,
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
}
