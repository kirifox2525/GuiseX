package com.houvven.guise.ui.components.miuix

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.*
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

private typealias MenuLayer = @Composable BoxScope.() -> Unit
private val LocalMenus = staticCompositionLocalOf<MutableList<MenuLayer>> { error("Missing GlassMenuHost") }
internal val LocalSceneBackdrop = staticCompositionLocalOf<Backdrop?> { null }

@Composable
internal fun rememberSceneBackdrop(backgroundColor: Color = MiuixTheme.colorScheme.surface) =
    if (isRuntimeShaderSupported()) rememberLayerBackdrop(backgroundColor = backgroundColor) else null

@Composable
internal fun GlassMenuHost(
    backgroundColor: Color = MiuixTheme.colorScheme.surface,
    overlay: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val scene = rememberSceneBackdrop(backgroundColor)
    val menus = remember { mutableStateListOf<MenuLayer>() }
    CompositionLocalProvider(LocalMenus provides menus, LocalSceneBackdrop provides scene) {
        Box(Modifier.fillMaxSize()) {
            // Record only the page. Sampling a layer containing its own popup causes feedback.
            Box(Modifier.fillMaxSize().then(if (scene != null) Modifier.layerBackdrop(scene) else Modifier)) { content() }
            menus.forEach { layer -> key(layer) { layer() } }
            overlay()
        }
    }
}

@Composable
internal fun GlassActionMenu(
    icon: ImageVector,
    description: String,
    items: List<DropdownItem>,
    collapseOnSelection: Boolean = true,
    secondaryItems: List<DropdownItem> = emptyList(),
) {
    val menus = LocalMenus.current
    val anchor = rememberGlassPopupAnchor()
    val scene = LocalSceneBackdrop.current
    var expanded by remember { mutableStateOf(false) }
    val entries by rememberUpdatedState(buildList {
        add(DropdownEntry(items))
        if (secondaryItems.isNotEmpty()) add(DropdownEntry(secondaryItems))
    })
    // Keep the overlay composed while the popup morphs back into its button.
    val layer: MenuLayer = remember(anchor, icon, scene, collapseOnSelection) {
        {
            GlassIconDropdownMenu(
                show = expanded,
                onDismissRequest = { expanded = false },
                anchor = anchor,
                anchorContent = { Icon(icon, null, Modifier.size(UiSpacing.ActionIcon)) },
                entries = entries,
                backdrop = scene,
                sizing = GlassPopupSizing(maxWidth = 360.dp, safeMargin = 16.dp),
                collapseOnSelection = collapseOnSelection,
            )
        }
    }
    DisposableEffect(menus, layer) {
        menus.add(layer)
        onDispose { menus.remove(layer) }
    }
    TopBarButton(
        icon = icon,
        description = description,
        onClick = { expanded = !expanded },
        modifier = Modifier.glassPopupAnchor(
            anchor = anchor,
            cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
            floating = true,
        ),
        iconModifier = Modifier.glassPopupAnchorContent(anchor),
    )
}
