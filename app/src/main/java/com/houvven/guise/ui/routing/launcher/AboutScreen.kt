package com.houvven.guise.ui.routing.launcher

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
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
import com.houvven.guise.ui.components.miuix.LocalSceneBackdrop
import com.houvven.guise.ui.components.miuix.TopBarButton
import com.houvven.guise.ui.components.miuix.UiSpacing
import com.houvven.guise.ui.components.miuix.effect.Os3Background
import com.houvven.guise.ui.components.miuix.rememberCombinedBackdrop
import com.houvven.guise.ui.components.miuix.rememberSceneBackdrop
import com.houvven.guise.update.AppUpdateManager
import com.houvven.guise.util.android.IntentUtils
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AboutScreen(onBack: () -> Unit) {
    AboutScene(wide = LocalWideNavigation.current, onBack = onBack)
}

@Composable
private fun AboutScene(wide: Boolean, onBack: () -> Unit) {
    val scroll = rememberScrollState()
    val heroTravel = remember { mutableIntStateOf(0) }
    val progress = remember(scroll) {
        { (scroll.value.toFloat() / heroTravel.intValue.coerceAtLeast(1)).coerceIn(0f, 1f) }
    }
    val background = rememberSceneBackdrop()
    Os3Background(
        wide = wide,
        modifier = Modifier.fillMaxSize(),
        bgModifier = if (background != null) Modifier.layerBackdrop(background) else Modifier,
        alpha = { 1f - progress() },
    ) {
        // Keep the shader full-window while the controls stay clear of the glass rail.
        Box(Modifier.fillMaxSize().tabletPaneInsets()) {
            AboutContent(onBack, scroll, background, heroTravel, progress)
        }
    }
}

@Composable
private fun AboutContent(
    onBack: () -> Unit,
    scroll: ScrollState,
    background: Backdrop?,
    heroTravel: MutableIntState,
    progress: () -> Float,
) {
    val receiptCode = remember { mutableStateOf<DonatePays?>(null) }
    val showKirifoxSheet = remember { mutableStateOf(false) }
    val showMaintainerSheet = remember { mutableStateOf(false) }
    val showDonationSheet = remember { mutableStateOf(false) }
    val showOpenSourceLicenses = remember { mutableStateOf(false) }

    val showTitle by remember(progress) { derivedStateOf { progress() >= 0.45f } }
    val titleAlpha by animateFloatAsState(if (showTitle) 1f else 0f, tween(200))
    GuisePageScaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            val content = LocalPageBackdrop.current
            val contentBackdrop = if (background != null && content != null) {
                rememberCombinedBackdrop(background, content)
            } else background
            GlassTopAppBar(
                title = stringResource(R.string.settings_about),
                isContentScrolled = scroll.canScrollBackward,
                expandable = false,
                backdrop = contentBackdrop,
                progressiveBlur = contentBackdrop != null,
                // The background is already fading while the cards travel through the hero.
                // Reveal the blur band only as the first card gets close to the bar.
                backgroundAlpha = { ((progress() - 0.8f) / 0.2f).coerceIn(0f, 1f) },
                titleAlpha = { titleAlpha },
                navigationIcon = { TopBarButton(GuiseIcons.Back, onClick = onBack) },
            )
        },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val top = padding.calculateTopPadding()
            val bottom = padding.calculateBottomPadding()
            val viewport = (maxHeight - top - bottom).coerceAtLeast(0.dp)
            val shortViewport = viewport < 480.dp
            Layout(
                modifier = Modifier.fillMaxSize(),
                content = {
                    AboutHero(
                        background = background,
                        modifier = Modifier.fillMaxWidth()
                            .padding(padding)
                            .padding(top = if (shortViewport) 56.dp else 92.dp,
                                bottom = if (shortViewport) 80.dp else 126.dp),
                        progress = progress,
                    )
                    Column(
                        modifier = Modifier.fillMaxSize()
                            .verticalScroll(scroll)
                            .padding(padding)
                            .padding(horizontal = UiSpacing.Page),
                    ) {
                        // The cards scroll independently of the logo, like the Miuix demo.
                        Spacer(Modifier.layout { measurable, constraints ->
                            val height = heroTravel.intValue
                            val spacer = measurable.measure(constraints.copy(
                                minHeight = height, maxHeight = height,
                            ))
                            layout(spacer.width, spacer.height) { spacer.placeRelative(0, 0) }
                        })
                        Box(Modifier.fillMaxWidth().heightIn(min = viewport)) {
                            AboutInfoCard(
                                onKirifox = { showKirifoxSheet.value = true },
                                onMaintainer = { showMaintainerSheet.value = true },
                                onDonate = { showDonationSheet.value = true },
                                onLicenses = { showOpenSourceLicenses.value = true },
                            )
                        }
                    }
                },
            ) { measurables, constraints ->
                val hero = measurables[0].measure(constraints.copy(minHeight = 0))
                heroTravel.intValue = (hero.height - top.roundToPx() - bottom.roundToPx()).coerceAtLeast(0)
                val info = measurables[1].measure(constraints)
                layout(info.width, info.height) {
                    hero.placeRelative(0, 0)
                    info.placeRelative(0, 0)
                }
            }
        }
    }

    receiptCode.value?.let { payment ->
        val bitmap = remember(payment) { payment.base64.toBitmap().asImageBitmap() }
        val windowHeight = LocalWindowInfo.current.containerSize.height
        val maxHeight = with(LocalDensity.current) { windowHeight.toDp() * 0.65f }
        val ratio = bitmap.width.toFloat() / bitmap.height
        val close = { receiptCode.value = null }
        GuiseDialog(
            onDismissRequest = close,
            largeScreen = true,
            title = stringResource(
                when (payment) {
                    DonatePays.ALIPAY -> R.string.donate_alipay
                    DonatePays.WECHAT -> R.string.donate_wechat
                },
            ),
            text = {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .widthIn(max = minOf(320.dp, maxHeight * ratio))
                            .fillMaxWidth()
                            .aspectRatio(ratio)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                }
            },
            confirmButton = {
                ActionButton(onClick = close) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }
    val pendingPayment = remember { mutableStateOf<DonatePays?>(null) }
    ContributorSheet(
        show = showKirifoxSheet.value,
        title = stringResource(R.string.guisex_maintainer_name),
        intro = stringResource(R.string.guisex_maintainer_intro),
        profileUrl = "https://github.com/kirifox2525",
        onDismiss = { showKirifoxSheet.value = false },
    ) {
        Text(stringResource(R.string.guisex_maintainer_support))
        DonationNotes()
        Button(
            onClick = { IntentUtils.openBrowser("https://afdian.com/a/kirifox2525") },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.donate_afdian))
        }
    }
    ContributorSheet(
        show = showMaintainerSheet.value,
        title = stringResource(R.string.maintainer_name),
        intro = stringResource(R.string.maintainer_intro),
        profileUrl = "https://github.com/daxiaamu",
        onDismiss = { showMaintainerSheet.value = false },
    ) {
        Text(stringResource(R.string.maintainer_no_donations))
        Text(stringResource(R.string.maintainer_support_original_author))
        DonationMinorsWarning()
    }
    ContributorSheet(
        show = showDonationSheet.value,
        title = stringResource(R.string.original_author_name),
        intro = stringResource(R.string.original_author_intro),
        profileUrl = "https://github.com/Houvven",
        onDismiss = { showDonationSheet.value = false },
        onDismissFinished = {
            pendingPayment.value?.let { receiptCode.value = it }
            pendingPayment.value = null
        },
    ) {
        Text(stringResource(R.string.original_author_donation_description))
        DonationNotes()
        Button(
            onClick = {
                pendingPayment.value = DonatePays.ALIPAY
                showDonationSheet.value = false
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.donate_alipay))
        }
        Button(
            onClick = {
                pendingPayment.value = DonatePays.WECHAT
                showDonationSheet.value = false
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.donate_wechat))
        }
    }
    OpenSourceLicensesSheet(
        show = showOpenSourceLicenses.value,
        onDismiss = { showOpenSourceLicenses.value = false },
    )
}

@Composable
private fun DonationMinorsWarning() {
    Text(
        text = stringResource(R.string.donation_minors_warning),
        style = MiuixTheme.textStyles.button,
        color = MiuixTheme.colorScheme.error,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun DonationNotes() {
    DonationMinorsWarning()
    Text(
        text = stringResource(R.string.donation_nickname_note),
        style = MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    )
}

@Composable
private fun ContributorSheet(
    show: Boolean,
    title: String,
    intro: String,
    profileUrl: String,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    GlassBottomSheet(
        show = show,
        backdrop = LocalSceneBackdrop.current,
        title = title,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
    ) { insets ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(insets)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = UiSpacing.Content),
            verticalArrangement = Arrangement.spacedBy(UiSpacing.Gap),
        ) {
            GlassCard(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(UiSpacing.Content),
                    verticalArrangement = Arrangement.spacedBy(UiSpacing.Gap),
                ) {
                    Text(intro)
                    Button(
                        onClick = { IntentUtils.openBrowser(profileUrl) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("GitHub")
                    }
                    HorizontalDivider()
                    content()
                }
            }
            GlassDialogButton(
                role = GlassDialogButtonRole.Primary,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.close))
            }
        }
    }
}

@Composable
private fun heroInk(background: Backdrop?): Modifier {
    if (background == null) return Modifier
    val dark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    // Miuix Demo's logo blend: sample only the OS3 layer, masked by the glyphs.
    val blend = remember(dark) {
        if (dark) {
            listOf(
                BlendColorEntry(Color(0xe6a1a1a1), BlurBlendMode.ColorDodge),
                BlendColorEntry(Color(0x4de6e6e6), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af500), BlurBlendMode.Lab),
            )
        } else {
            listOf(
                BlendColorEntry(Color(0xcc4a4a4a), BlurBlendMode.ColorBurn),
                BlendColorEntry(Color(0xff4f4f4f), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af200), BlurBlendMode.Lab),
            )
        }
    }
    return Modifier.textureBlur(
        backdrop = background,
        shape = RectangleShape,
        blurRadius = 100f,
        noiseCoefficient = BlurDefaults.NoiseCoefficient,
        colors = BlurDefaults.blurColors(blendColors = blend),
        contentBlendMode = BlendMode.DstIn,
    )
}

@Composable
private fun AboutHero(modifier: Modifier, progress: () -> Float, background: Backdrop?) {
    val ink = heroInk(background)
    val colors = MiuixTheme.colorScheme
    val fullyCollapsed by remember(progress) { derivedStateOf { progress() >= 0.5f } }
    Column(
        modifier = modifier.then(if (fullyCollapsed) Modifier.clearAndSetSemantics {} else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.guise_mark),
            contentDescription = null,
            colorFilter = ColorFilter.tint(colors.onBackground),
            modifier = Modifier.size(100.dp).aboutHeroExit(progress, start = 0.35f).then(ink),
        )
        Text(
            text = stringResource(R.string.app_name),
            modifier = Modifier.padding(top = 12.dp, bottom = 5.dp)
                .aboutHeroExit(progress, start = 0.20f).then(ink),
            fontSize = 35.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onBackground,
        )
        Text(
            text = appVersionLabel,
            modifier = Modifier.aboutHeroExit(progress, start = 0.05f),
            style = MiuixTheme.textStyles.body2,
            color = colors.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun AboutInfoCard(
    onKirifox: () -> Unit,
    onMaintainer: () -> Unit,
    onDonate: () -> Unit,
    onLicenses: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(UiSpacing.Gap)) {
        GlassCard(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
            val checking = AppUpdateManager.checking
            ArrowPreference(
                title = stringResource(R.string.update_notification_channel),
                enabled = !checking,
                endActions = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (checking) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        }
                        AboutEndLabel(stringResource(R.string.update_check_action))
                        if (AppUpdateManager.detectedUpdate != null) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(MiuixTheme.colorScheme.error))
                        }
                    }
                },
                onClick = { AppUpdateManager.check(manual = true) },
            )
        }
        GlassCard(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
            val rowPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            // Equal weights let the tallest contributor determine the height of all three rows.
            Column(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                ArrowPreference(
                    insideMargin = rowPadding,
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.guisex_maintainer_name),
                    onClick = onKirifox,
                    summary = stringResource(R.string.guisex_maintainer_description, stringResource(R.string.app_name)),
                )
                ArrowPreference(
                    insideMargin = rowPadding,
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.maintainer_name),
                    onClick = onMaintainer,
                    summary = stringResource(R.string.maintainer_description),
                )
                ArrowPreference(
                    insideMargin = rowPadding,
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.original_author_name),
                    summary = stringResource(R.string.original_author_entry_description),
                    onClick = onDonate,
                )
            }
        }
        GlassCard(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
            ArrowPreference(
                title = stringResource(R.string.settings_view_source_code),
                endActions = { AboutEndLabel("GitHub") },
                onClick = { IntentUtils.openBrowser("https://github.com/kirifox2525/GuiseX") },
            )
            ArrowPreference(
                title = stringResource(R.string.settings_open_source_licenses),
                onClick = onLicenses,
            )
        }
    }
}

@Composable
private fun AboutEndLabel(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.body2,
        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
    )
}

private fun Modifier.aboutHeroExit(progress: () -> Float, start: Float): Modifier = graphicsLayer {
    val phase = ((progress() - start) / 0.15f).coerceIn(0f, 1f)
    alpha = 1f - phase
    val scale = 1f - 0.05f * phase
    scaleX = scale
    scaleY = scale
}
