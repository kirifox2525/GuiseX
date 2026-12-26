package com.houvven.guise.ui.routing.launcher

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.houvven.guise.R
import com.houvven.guise.constant.DonatePays
import com.houvven.guise.module.ktx.toBitmap
import com.houvven.guise.ui.appVersionLabel
import com.houvven.guise.ui.components.miuix.ActionButton
import com.houvven.guise.ui.components.miuix.GuiseDialog
import com.houvven.guise.ui.components.miuix.GuiseIcons
import com.houvven.guise.ui.components.miuix.GuisePageScaffold
import com.houvven.guise.ui.components.miuix.LocalPageBackdrop
import com.houvven.guise.ui.components.miuix.PreferenceRow
import com.houvven.guise.ui.components.miuix.TopBarButton
import com.houvven.guise.ui.components.miuix.UiSpacing
import com.houvven.guise.ui.components.miuix.effect.Os3Background
import com.houvven.guise.ui.components.simplify.SimplifyImage
import com.houvven.guise.update.AppUpdateManager
import com.houvven.guise.util.android.IntentUtils
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowBottomSheet

@Composable
internal fun AboutScreen(onBack: () -> Unit) {
    val scroll = rememberScrollState()
    val fadeDistance = with(LocalDensity.current) { 340.dp.toPx() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Os3Background(
            wide = useWideNavigation(maxWidth, maxHeight),
            modifier = Modifier.fillMaxSize(),
            alpha = { 1f - (scroll.value / fadeDistance).coerceIn(0f, 1f) },
        ) {
            AboutContent(onBack = onBack, scroll = scroll)
        }
    }
}

@Composable
internal fun AboutContent(onBack: () -> Unit, scroll: ScrollState, modifier: Modifier = Modifier) {
    val receiptCode = remember { mutableStateOf<Bitmap?>(null) }
    val showDonationDialog = remember { mutableStateOf(false) }
    val showOpenSourceLicenses = remember { mutableStateOf(false) }

    val colors = MiuixTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    val cardColors = CardDefaults.defaultColors(
        color = colors.onSurface.copy(alpha = if (dark) 0.085f else 0.05f),
        contentColor = colors.onSurface,
    )
    val rail = LocalRail.current
    val titleDistance = with(LocalDensity.current) { 64.dp.toPx() }
    GuisePageScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            val contentBackdrop = LocalPageBackdrop.current
            GlassTopAppBar(
                title = stringResource(R.string.settings_about),
                isContentScrolled = scroll.canScrollBackward,
                expandable = false,
                backdrop = contentBackdrop,
                progressiveBlur = contentBackdrop != null,
                titleAlpha = { (scroll.value / titleDistance).coerceAtMost(1f) * (rail?.progress ?: 1f) },
                backgroundAlpha = { (scroll.value / titleDistance).coerceAtMost(1f) },
                navigationIcon = { TopBarButton(GuiseIcons.Back, onClick = onBack) },
            )
        },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val viewportHeight = maxHeight - padding.calculateTopPadding() - padding.calculateBottomPadding()
            val heroHeight = (viewportHeight * 0.46f).coerceIn(212.dp, 360.dp)
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .padding(padding)
                    .padding(horizontal = UiSpacing.Page)
                    .padding(bottom = UiSpacing.Content),
                verticalArrangement = Arrangement.spacedBy(UiSpacing.Gap),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(min = heroHeight).padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        modifier = Modifier
                            .size(88.dp)
                            .aboutHeroExit(scroll, start = 96.dp, distance = 72.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(colorResource(R.color.ic_launcher_background)),
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        modifier = Modifier
                            .padding(top = 12.dp, bottom = 4.dp)
                            .aboutHeroExit(scroll, start = 48.dp, distance = 60.dp),
                        fontSize = 35.sp,
                        fontWeight = FontWeight.Bold,
                        color = lerp(colors.onSurface, if (dark) Color(0xFF9273E4) else colors.primary, 0.72f),
                    )
                    Text(
                        text = appVersionLabel,
                        modifier = Modifier.aboutHeroExit(scroll, start = 16.dp, distance = 56.dp),
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
                Card(Modifier.fillMaxWidth(), colors = cardColors) {
                    PreferenceRow(
                        headlineContent = { Text(stringResource(R.string.update_notification_channel)) },
                        leadingContent = { Icon(GuiseIcons.Info, null) },
                        trailingContent = {
                            ActionButton(
                                onClick = { AppUpdateManager.check(manual = true) },
                                enabled = !AppUpdateManager.checking,
                            ) {
                                if (AppUpdateManager.checking) {
                                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    text = stringResource(R.string.update_check_action),
                                    style = MiuixTheme.textStyles.button,
                                )
                                if (AppUpdateManager.detectedUpdate != null) {
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(MiuixTheme.colorScheme.error),
                                    )
                                }
                            }
                        },
                    )
                }
                Card(Modifier.fillMaxWidth(), colors = cardColors) {
                    PreferenceRow(
                        headlineContent = { Text(stringResource(R.string.maintainer_name)) },
                        supportingContent = { Text(stringResource(R.string.maintainer_description)) },
                        leadingContent = { Icon(GuiseIcons.Profile, contentDescription = null) },
                    )
                    PreferenceRow(
                        headlineContent = { Text(stringResource(R.string.original_author_name)) },
                        supportingContent = {
                            Text(stringResource(R.string.original_author_entry_description))
                        },
                        leadingContent = { Icon(GuiseIcons.OriginalAuthor, contentDescription = null) },
                        trailingContent = {
                            Icon(GuiseIcons.Forward, contentDescription = null)
                        },
                        modifier = Modifier.clickable { showDonationDialog.value = true },
                    )
                }
                Card(Modifier.fillMaxWidth(), colors = cardColors) {
                    LinkSettingItem(
                        icon = GuiseIcons.SourceCode,
                        title = stringResource(R.string.settings_view_source_code),
                        summary = stringResource(R.string.settings_view_source_code_summary),
                        url = "https://github.com/kirifox2525/GuiseX",
                    )
                    PreferenceRow(
                        headlineContent = { Text(stringResource(R.string.settings_open_source_licenses)) },
                        supportingContent = {
                            Text(stringResource(R.string.settings_open_source_licenses_summary))
                        },
                        leadingContent = { Icon(GuiseIcons.Licenses, contentDescription = null) },
                        trailingContent = {
                            Icon(GuiseIcons.Forward, contentDescription = null)
                        },
                        modifier = Modifier.clickable { showOpenSourceLicenses.value = true },
                    )
                }
            }
        }
    }

    receiptCode.value?.let { bitmap ->
        WindowBottomSheet(show = true, onDismissRequest = { receiptCode.value = null }) {
            Spacer(modifier = Modifier.height(1.dp))
            SimplifyImage(bitmap.asImageBitmap(), contentScale = ContentScale.Fit)
        }
    }
    if (showDonationDialog.value) {
        GuiseDialog(
            onDismissRequest = { showDonationDialog.value = false },
            icon = { Icon(GuiseIcons.Donation, contentDescription = null) },
            title = { Text(stringResource(R.string.original_author_name)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(UiSpacing.Gap)) {
                    Text(stringResource(R.string.maintainer_donation_notice))
                    Text(stringResource(R.string.original_author_donation_description))
                    Text(
                        text = stringResource(R.string.donation_minors_warning),
                        style = MiuixTheme.textStyles.button,
                        color = MiuixTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.donation_nickname_note),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Button(
                        onClick = {
                            showDonationDialog.value = false
                            receiptCode.value = DonatePays.ALIPAY.base64.toBitmap()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.donate_alipay))
                    }
                    Button(
                        onClick = {
                            showDonationDialog.value = false
                            receiptCode.value = DonatePays.WECHAT.base64.toBitmap()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.donate_wechat))
                    }
                }
            },
            confirmButton = {
                ActionButton(onClick = { showDonationDialog.value = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
    if (showOpenSourceLicenses.value) {
        OpenSourceLicensesSheet {
            showOpenSourceLicenses.value = false
        }
    }
}

@Composable
private fun LinkSettingItem(icon: ImageVector, title: String, summary: String, url: String) {
    PreferenceRow(
        headlineContent = { Text(title) },
        supportingContent = {
            Text(summary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = {
            Icon(GuiseIcons.Forward, contentDescription = null)
        },
        modifier = Modifier.clickable { IntentUtils.openBrowser(url) },
    )
}

@Composable
private fun Modifier.aboutHeroExit(scroll: ScrollState, start: Dp, distance: Dp): Modifier {
    val density = LocalDensity.current
    val startPx = with(density) { start.toPx() }
    val distancePx = with(density) { distance.toPx() }
    return graphicsLayer {
        val progress = ((scroll.value - startPx) / distancePx).coerceIn(0f, 1f)
        alpha = 1f - progress
        val scale = 1f - 0.035f * progress
        scaleX = scale
        scaleY = scale
    }
}
