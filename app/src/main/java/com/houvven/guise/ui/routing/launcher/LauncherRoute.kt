package com.houvven.guise.ui.routing.launcher

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.dp
import com.houvven.guise.R
import com.houvven.guise.ui.routing.PREDICTIVE_BACK_BACKGROUND_MIN_SCALE
import com.houvven.guise.ui.routing.PREDICTIVE_BACK_BACKGROUND_OFFSET_DIVISOR
import com.houvven.guise.ui.routing.editor.DeployConfigEditScreen
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.launch

private enum class LauncherScreenType(
    val label: @Composable () -> String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    DEPLOY(
        { stringResource(id = R.string.action_deploy) },
        Icons.Outlined.Sell,
        Icons.Rounded.Sell
    ),
    TEMPLATE(
        { stringResource(id = R.string.action_template) },
        Icons.Outlined.Layers,
        Icons.Rounded.Layers
    ),
    LOG(
        { stringResource(id = R.string.action_log) },
        Icons.Outlined.Description,
        Icons.Rounded.Description
    ),
    SETTINGS(
        { stringResource(id = R.string.action_setting) },
        Icons.Outlined.Settings,
        Icons.Rounded.Settings
    )
}

@Composable
internal fun LauncherTopBar(
    title: String,
    scrollBehavior: ScrollBehavior,
    actions: @Composable RowScope.() -> Unit = {},
    expandable: Boolean = true,
    bottomContent: @Composable () -> Unit = {},
) {
    TopAppBar(
        title = title, scrollBehavior = scrollBehavior, actions = actions,
        expandable = expandable, bottomContent = bottomContent,
    )
}

@Composable
private fun LauncherContent(onOpen: (String, String) -> Unit) {
    var page by rememberSaveable { mutableStateOf(LauncherScreenType.DEPLOY) }
    val state = rememberSaveableStateHolder()
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        AnimatedContent(
            targetState = page,
            modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(),
            transitionSpec = {
                val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                (slideInHorizontally(tween(205, easing = LinearOutSlowInEasing)) { direction * it / 32 } +
                    fadeIn(tween(135))) togetherWith
                    (slideOutHorizontally(tween(140)) { -direction * it / 44 } + fadeOut(tween(95)))
            },
            label = "Launcher page",
        ) { screen ->
            state.SaveableStateProvider(screen.name) {
                when (screen) {
                    LauncherScreenType.DEPLOY -> DeployScreen { onOpen(it.label, it.packageName) }
                    LauncherScreenType.TEMPLATE -> TemplateScreen()
                    LauncherScreenType.LOG -> LogScreen()
                    LauncherScreenType.SETTINGS -> SettingScreen()
                }
            }
        }
        NavigationBar {
            LauncherScreenType.entries.forEach { item ->
                NavigationBarItem(
                    selected = page == item,
                    onClick = { page = item },
                    icon = if (page == item) item.selectedIcon else item.icon,
                    label = item.label(),
                )
            }
        }
    }
}

@Composable
fun LauncherRoute() {
    var editorName by rememberSaveable { mutableStateOf<String?>(null) }
    var editorPackageName by rememberSaveable { mutableStateOf<String?>(null) }
    var editorBackProgress by remember { mutableFloatStateOf(0f) }
    var editorBackFromRight by remember { mutableStateOf(false) }

    val editorOpen = editorName != null && editorPackageName != null
    Box(
        Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
    ) {
        val scope = rememberCoroutineScope()
        val entry = remember(editorOpen) { Animatable(if (editorOpen) 0f else 1f) }
        LaunchedEffect(editorOpen) {
            if (editorOpen) {
                entry.animateTo(1f, tween(310, easing = LinearOutSlowInEasing))
            }
        }
        Box(
            Modifier.graphicsLayer {
                if (editorOpen) {
                    val progress = 1f - entry.value * (1f - editorBackProgress.coerceIn(0f, 1f))
                    val backgroundScale = PREDICTIVE_BACK_BACKGROUND_MIN_SCALE +
                        ((1f - PREDICTIVE_BACK_BACKGROUND_MIN_SCALE) * progress)
                    scaleX = backgroundScale
                    scaleY = backgroundScale
                    translationX = size.width *
                        (1f - progress) /
                        PREDICTIVE_BACK_BACKGROUND_OFFSET_DIVISOR *
                        if (editorBackFromRight) -1f else 1f
                }
            },
        ) {
            LauncherContent { name, packageName ->
                editorBackProgress = 0f
                editorBackFromRight = false
                editorName = name
                editorPackageName = packageName
            }
        }

        val openEditorName = editorName
        val openEditorPackageName = editorPackageName
        if (openEditorName != null && openEditorPackageName != null) {
            Box(Modifier.graphicsLayer {
                translationX = size.width * 0.22f * (1f - entry.value)
                alpha = entry.value
            }) {
                DeployConfigEditScreen(
                    name = openEditorName,
                    packageName = openEditorPackageName,
                    onExit = {
                        scope.launch {
                            // Predictive back has already moved the editor off screen.
                            if (editorBackProgress < 0.95f) entry.animateTo(0f, tween(220))
                            editorName = null
                            editorPackageName = null
                            editorBackProgress = 0f
                        }
                    },
                    onBackProgressChanged = { progress, fromRight ->
                        editorBackProgress = progress
                        editorBackFromRight = fromRight
                    },
                )
            }
        }
    }
}
