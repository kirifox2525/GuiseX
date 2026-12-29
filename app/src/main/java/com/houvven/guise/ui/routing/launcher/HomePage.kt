package com.houvven.guise.ui.routing.launcher

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.houvven.guise.BuildConfig
import com.houvven.guise.ContextAmbient
import com.houvven.guise.R
import com.houvven.guise.ui.appVersionLabel
import com.houvven.guise.ui.components.miuix.GuisePageScaffold
import com.houvven.guise.ui.components.miuix.UiSpacing
import com.houvven.guise.ui.theme.itemSummary
import com.houvven.guise.ui.theme.itemTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Document
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Processor
import top.yukonga.miuix.kmp.icon.symbol.Tags
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class FrameworkInfo(val name: String, val apiVersion: Int)

@Composable
internal fun HomePage(onLog: () -> Unit, onAbout: () -> Unit) {
    val service by ContextAmbient.serviceState.collectAsStateWithLifecycle()
    val framework by produceState<Result<FrameworkInfo>?>(null, service) {
        val current = service
        value = null
        if (current != null) {
            value = withContext(Dispatchers.IO) {
                runCatching { FrameworkInfo(current.frameworkName, current.apiVersion) }
            }
        }
    }
    val info = if (service != null) framework?.getOrNull() else null
    val scroll = rememberScrollState()
    val behavior = MiuixScrollBehavior()
    GuisePageScaffold(
        modifier = Modifier.nestedScroll(behavior.nestedScrollConnection),
        isContentScrolled = { scroll.canScrollBackward },
        topBar = {
            LauncherTopBar(title = stringResource(R.string.app_name), scrollBehavior = behavior)
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(scroll)
                .padding(horizontal = UiSpacing.Page)
                .padding(
                    top = padding.calculateTopPadding() + UiSpacing.Gap,
                    bottom = padding.calculateBottomPadding() + LocalDockPadding.current + UiSpacing.Gap,
                ),
            verticalArrangement = Arrangement.spacedBy(UiSpacing.Gap),
        ) {
            ActivationCard(
                active = service != null,
                warning = service != null && framework?.isFailure == true,
                apiVersion = info?.apiVersion,
            )
            Card(Modifier.fillMaxWidth()) {
                HomeInfo(HomeIcons.Framework, stringResource(R.string.home_framework),
                    info?.name ?: stringResource(R.string.home_unavailable))
                HomeInfo(MiuixIcons.Symbol.Tags.toImageVector(weight = SymbolWeights.Medium), stringResource(R.string.package_name), BuildConfig.APPLICATION_ID)
            }
            Card(Modifier.fillMaxWidth()) {
                HomeInfo(HomeIcons.System, stringResource(R.string.home_system_version),
                    "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                HomeInfo(MiuixIcons.Symbol.Processor.toImageVector(weight = SymbolWeights.Medium), stringResource(R.string.home_architecture),
                    Build.SUPPORTED_ABIS.firstOrNull() ?: stringResource(R.string.home_unavailable))
            }
            Card(Modifier.fillMaxWidth()) {
                ArrowPreference(
                    title = stringResource(R.string.action_log),
                    startAction = { HomeIcon(MiuixIcons.Symbol.Document.toImageVector(weight = SymbolWeights.Medium), Modifier.padding(end = 4.dp)) },
                    onClick = onLog,
                )
                ArrowPreference(
                    title = stringResource(R.string.settings_about),
                    startAction = { HomeIcon(MiuixIcons.Symbol.Info.toImageVector(weight = SymbolWeights.Medium), Modifier.padding(end = 4.dp)) },
                    onClick = onAbout,
                )
            }
        }
    }
}

@Composable
private fun ActivationCard(active: Boolean, warning: Boolean, apiVersion: Int?) {
    val scheme = MiuixTheme.colorScheme
    val dynamic = MiuixTheme.isDynamicColor
    val dark = scheme.surface.luminance() < 0.5f
    val background = when {
        warning -> if (dark) Color(0xFF422F12) else Color(0xFFFFF1D5)
        !active -> scheme.errorContainer
        dynamic -> scheme.secondaryContainerVariant
        dark -> Color(0xFF1A3825)
        else -> Color(0xFFDFFAE4)
    }
    val ink = when {
        warning -> scheme.onSurfaceContainer
        !active -> scheme.onErrorContainer
        dynamic -> scheme.onSecondaryContainerVariant
        else -> scheme.onSurfaceContainer
    }
    val accent = when {
        warning -> if (dark) Color(0xFFFFBE46) else Color(0xFFB96B00)
        !active -> scheme.error
        dynamic -> scheme.primary.copy(alpha = 0.8f)
        else -> Color(0xFF36D167)
    }
    val symbol = when {
        warning -> R.drawable.ic_round_warning_24
        !active -> R.drawable.ic_round_error_outline_24
        else -> R.drawable.ic_home_activated
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(color = background, contentColor = ink),
        showIndication = false,
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 110.dp).clipToBounds()) {
            Box(Modifier.matchParentSize(), contentAlignment = Alignment.BottomEnd) {
                // Keep the punctuation visible while cropping the decorative outer edge.
                Icon(
                    imageVector = ImageVector.vectorResource(symbol),
                    contentDescription = null,
                    modifier = Modifier.offset(x = 27.dp, y = when {
                        warning -> 20.dp
                        !active -> 24.dp
                        else -> 31.dp
                    }).size(110.dp),
                    tint = accent,
                )
            }
            Column(
                Modifier.heightIn(min = 110.dp).padding(
                    start = 16.dp, end = 80.dp,
                    top = 14.dp, bottom = 10.dp,
                ),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(stringResource(if (active) R.string.home_active else R.string.home_inactive),
                        color = ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.home_version, appVersionLabel.removePrefix("v")),
                        color = ink, fontSize = 15.sp)
                }
                if (apiVersion != null) {
                    Text("API $apiVersion", modifier = Modifier.padding(top = 4.dp),
                        color = ink, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun HomeInfo(icon: ImageVector, title: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.Content, vertical = UiSpacing.Gap),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HomeIcon(icon)
        Column {
            Text(title, style = MiuixTheme.textStyles.itemTitle)
            Text(value, style = MiuixTheme.textStyles.itemSummary, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        }
    }
}

@Composable
private fun HomeIcon(icon: ImageVector, modifier: Modifier = Modifier) {
    Icon(icon, null, modifier.size(24.dp), tint = MiuixTheme.colorScheme.onSurface)
}

private object HomeIcons {
    private fun outline(name: String, path: String) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            addPath(
                pathData = PathParser().parsePathString(path).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }.build()

    val Framework = outline("Framework", "M3,7 L12,2.5 L21,7 L12,11.5 Z M3,12 L12,16.5 L21,12 M3,17 L12,21.5 L21,17")
    val System = outline("System", "M5,20 V11 C2,9 2,5 5,3 V7 H9 V3 C12,5 12,9 9,11 V20 Q7,22 5,20 Z M18,3 V10 M16,3 H20 M16,10 H20 V19 Q20,21 18,21 Q16,21 16,19 Z")
}
