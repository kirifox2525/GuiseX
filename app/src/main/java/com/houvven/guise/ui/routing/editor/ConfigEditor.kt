package com.houvven.guise.ui.routing.editor

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.houvven.guise.ui.components.miuix.GlassActionMenu
import com.houvven.guise.constant.AppConfigKey
import top.yukonga.miuix.kmp.basic.DropdownItem
import com.houvven.guise.R
import com.houvven.guise.device.DeviceCatalog
import com.houvven.guise.device.DeviceCatalogRepository
import com.houvven.guise.module.PresetAdapter
import com.houvven.guise.module.preset.CarrierPresetRepository
import com.houvven.guise.module.preset.PresetRepository
import com.houvven.guise.module.preset.TimeZonePresetRepository
import com.houvven.guise.ui.components.miuix.GuiseIcons
import com.houvven.guise.ui.components.miuix.GuisePageScaffold
import com.houvven.guise.ui.components.miuix.LocalSceneBackdrop
import com.houvven.guise.ui.components.miuix.TopBarButton
import com.houvven.guise.ui.components.miuix.UiSpacing
import com.houvven.guise.util.android.Randoms
import com.houvven.guise.xposed.config.ModuleConfig
import com.houvven.guise.xposed.config.ModuleConfigState
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.glass.glassSearchBarTransition
import top.yukonga.miuix.kmp.glass.rememberGlassSearchBarAlpha
import top.yukonga.miuix.kmp.theme.MiuixTheme

// Keep localized display names separate from the catalog keys used for selection and search.
private val brandLabels = mapOf(
    "360" to R.string.brand_360,
    "asus" to R.string.brand_asus,
    "blackshark" to R.string.brand_blackshark,
    "coolpad" to R.string.brand_coolpad,
    "google" to R.string.brand_google,
    "honor" to R.string.brand_honor,
    "huawei" to R.string.brand_huawei,
    "lenovo" to R.string.brand_lenovo,
    "letv" to R.string.brand_letv,
    "meizu" to R.string.brand_meizu,
    "xiaomi" to R.string.brand_xiaomi,
    "mitv" to R.string.brand_mitv,
    "motorola" to R.string.brand_motorola,
    "nokia" to R.string.brand_nokia,
    "nothing" to R.string.brand_nothing,
    "nubia" to R.string.brand_nubia,
    "oneplus" to R.string.brand_oneplus,
    "oppo" to R.string.brand_oppo,
    "realme" to R.string.brand_realme,
    "samsung" to R.string.brand_samsung,
    "smartisan" to R.string.brand_smartisan,
    "sony" to R.string.brand_sony,
    "vivo" to R.string.brand_vivo,
    "zhixuan" to R.string.brand_zhixuan,
    "zte" to R.string.brand_zte,
)

private class ModelPreset(
    override val label: String,
    val model: String,
    val mainland: Boolean,
    override val value: String,
) : PresetAdapter

private class PresetMenu(
    val title: String,
    val options: List<PresetAdapter>,
    val onSelect: (String) -> Unit,
)

@Composable
private fun ConfigEditorItems(
    state: ModuleConfigState,
    scroll: LazyListState,
    padding: PaddingValues,
    launch: (PresetMenu) -> Unit,
) {
    @Composable
    fun PresetInputBox(
        state: MutableState<String>,
        label: String,
        preset: List<PresetAdapter>,
        supportingText: String? = null,
        showOperateIcon: Boolean = true,
        validate: (String) -> Boolean = { true },
        randomGenerator: (() -> String)? = null,
        setValue: (String) -> Unit = { value -> state.value = value },
    ) = OperateInputBox(
        state = state,
        label = label,
        supportingText = supportingText,
        showOperateIcon = showOperateIcon,
        validate = validate,
        secondaryAction = randomGenerator?.let { generate ->
            InputFieldAction(
                icon = GuiseIcons.Randomize,
                contentDescription = stringResource(R.string.one_click_random),
                onClick = { setValue(generate()) },
            )
        },
        clickable = {
            launch(PresetMenu(label, preset, setValue))
        },
    )

    val resources = LocalResources.current
    val context = LocalContext.current
    val deviceCatalog by produceState<DeviceCatalog?>(null, context) {
        value = DeviceCatalogRepository.get(context)
    }
    var selectedDatabaseBrandKey by remember(state) { mutableStateOf<String?>(null) }
    LaunchedEffect(deviceCatalog, state) {
        if (selectedDatabaseBrandKey == null) {
            deviceCatalog?.brandForConfiguredValue(state.brand.value)?.let { brand ->
                selectedDatabaseBrandKey = brand.key
                normalizeConfiguredBrandIdentity(state, brand.buildBrand, brand.manufacturer)
            }
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    val brandPresets = remember(deviceCatalog, locale, resources) {
        deviceCatalog?.brands.orEmpty().map { brand ->
            object : PresetAdapter {
                override val label = brandLabels[brand.key]?.let { resources.getString(it) } ?: brand.displayName
                override val value = brand.key
            }
        }.sortedWith(brandPresetComparator(locale))
    }
    val presetCatalog = remember(context) { PresetRepository.get(context) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = scroll,
        contentPadding = padding,
    ) {
        item(key = "identity") {
            Title(text = stringResource(R.string.title_device_parameter))
            PresetInputBox(
                state = state.brand,
                label = stringResource(R.string.device_brand),
                preset = brandPresets,
                showOperateIcon = deviceCatalog != null,
                setValue = { databaseKey ->
                    deviceCatalog?.brandByKey(databaseKey)?.let { brand ->
                        selectedDatabaseBrandKey = databaseKey
                        applySelectedBrandIdentity(state, brand.buildBrand, brand.manufacturer)
                    }
                },
            )
            InputBox(state.manufacturer, stringResource(R.string.device_manufacturer))
            val modelBrand = selectedDatabaseBrandKey?.let { deviceCatalog?.brandByKey(it) }
            PresetInputBox(
                state = state.model,
                label = stringResource(R.string.device_model),
                preset = modelBrand?.let { brand ->
                    brand.models.map { device ->
                        val name = device.versionName?.let { "${device.name} ($it)" } ?: device.name
                        ModelPreset(
                            label = name,
                            model = device.model,
                            mainland = device.model in brand.mainlandModels,
                            value = "${device.model}:${device.resolvedDevice()}",
                        )
                    }
                }.orEmpty(),
                showOperateIcon = deviceCatalog != null && selectedDatabaseBrandKey != null,
                setValue = { value ->
                    applyDevicePreset(state, value)
                }
            )
        }
        item(key = "hardware") {
            InputBox(state.device, stringResource(R.string.device_device))
            InputBox(state.product, stringResource(R.string.device_product))
            InputBox(state.board, stringResource(R.string.device_board))
            InputBox(state.hardware, stringResource(R.string.device_cpu))
        }
        item(key = "version") {
            val localConfiguration = LocalConfiguration.current
            val equivalentSmallestWidthDp = state.densityDpi.value.toIntOrNull()
                ?.takeIf { it in 72..1000 && localConfiguration.smallestScreenWidthDp > 0 }
                ?.let { targetDensityDpi ->
                    (localConfiguration.smallestScreenWidthDp *
                        localConfiguration.densityDpi.toFloat() / targetDensityDpi).roundToInt()
                }
            val densitySummary = equivalentSmallestWidthDp?.let {
                stringResource(R.string.device_display_density_summary_with_dp, it)
            }
            Title(text = stringResource(R.string.title_system_info))
            InputBox(state.buildId, stringResource(R.string.device_build_id))

            PresetInputBox(
                state.androidVersion,
                stringResource(R.string.device_system_android_version),
                preset = presetCatalog.androidVersions.reversed(),
            ) { value ->
                state.androidVersion.value = value.substringBefore('|')
                value.substringAfter('|', missingDelimiterValue = "")
                    .takeIf(String::isNotBlank)
                    ?.let { state.sdkInt.value = it }
            }
            PresetInputBox(
                state = state.sdkInt,
                label = stringResource(R.string.device_system_api_level),
                preset = presetCatalog.sdkLevels.reversed(),
            )
            PresetInputBox(
                state = state.densityDpi,
                label = stringResource(R.string.device_display_density),
                preset = presetCatalog.densityDpi.reversed(),
                supportingText = densitySummary,
                validate = { value -> value.length <= 4 && value.all(Char::isDigit) },
            )
            RandomInputBox(
                state.fingerPrint,
                stringResource(R.string.device_system_finger_print),
            ) {
                val generatedBuildId = Randoms.randomBuildId(state.androidVersion.value)
                state.buildId.value = generatedBuildId
                Randoms.randomFingerprint(
                    brand = state.brand.value,
                    product = state.product.value,
                    device = state.device.value,
                    androidVersion = state.androidVersion.value,
                    buildId = generatedBuildId,
                )
            }
        }
        item(key = "network") {
            val carrierPresets = remember(context) { CarrierPresetRepository.get(context) }
            Title(text = stringResource(R.string.title_net_info))
            PresetInputBox(
                state = state.networkType,
                label = stringResource(R.string.net_type),
                preset = presetCatalog.networks,
            )
            InputBox(state.wifiSSID, stringResource(R.string.net_wifi_ssid))
            InputBox(state.wifiBSSID, stringResource(R.string.net_wifi_bssid))
            InputBox(state.wifiMacAddress, stringResource(R.string.net_wifi_mac))

            Title(text = stringResource(R.string.title_sim))
            PresetInputBox(
                state.simOperator,
                stringResource(R.string.net_sim_code),
                carrierPresets,
            ) { plmn ->
                carrierPresets.firstOrNull { it.plmn == plmn }?.let { carrier ->
                    state.simOperatorName.value = carrier.name
                    state.simOperator.value = carrier.plmn
                    state.simCountry.value = carrier.countryCode
                }
            }
            InputBox(state.simOperatorName, stringResource(R.string.net_sim_name))
            InputBox(state.simCountry, stringResource(R.string.net_sim_iso))
        }
        item(key = "identifiers") {
            Title(
                text = stringResource(R.string.title_unique_id),
                supportingText = stringResource(R.string.id_imei_summary),
            )
            RandomInputBox(
                state = state.imei,
                label = stringResource(R.string.id_imei),
            ) { Randoms.randomIMEI() }
            RandomInputBox(
                state.phoneNum,
                stringResource(R.string.id_phone_num)
            ) { Randoms.randomPhoneNum() }
            RandomInputBox(state.androidId, stringResource(R.string.id_ssaid)) {
                Randoms.randomAndroidId()
            }

            Title(text = stringResource(R.string.title_cell_location))
            InputBox(state.lac, stringResource(R.string.gsm_lac))
            InputBox(state.cid, stringResource(R.string.gsm_cid))
        }
        item(key = "location") {
            Title(text = stringResource(R.string.title_location_info))
            InputBox(state.longitude, stringResource(R.string.location_lng))
            InputBox(
                state.latitude,
                stringResource(R.string.location_lat),
                supportingText = stringResource(R.string.location_coordinates_summary),
            )
            SwitchGroup {
                SwitchRow(
                    state.randomOffset,
                    stringResource(R.string.location_offset),
                    summary = stringResource(R.string.location_offset_summary),
                )
            }
            if (state.randomOffset.value) {
                InputBox(
                    state = state.randomOffsetMeters,
                    label = stringResource(R.string.location_offset_distance),
                    supportingText = stringResource(R.string.location_offset_distance_summary),
                    validate = { value ->
                        value.isEmpty() || value.toDoubleOrNull()?.let {
                            it.isFinite() && it in 0.0..ModuleConfig.MAX_RANDOM_OFFSET_METERS
                        } == true
                    },
                )
            }
            SwitchGroup {
                SwitchRow(
                    state.makeWifiLocationFail,
                    stringResource(R.string.location_wifi_fail),
                    summary = stringResource(R.string.location_wifi_fail_summary),
                )
                SwitchRow(
                    state.makeCellLocationFail,
                    stringResource(R.string.location_cell_fail),
                    summary = stringResource(R.string.location_cell_fail_summary),
                )
            }
        }
        item(key = "build") {
            Title(text = stringResource(R.string.title_build_config))
            InputBox(state.versionCode, stringResource(R.string.build_config_version_code))
            InputBox(state.versionName, stringResource(R.string.build_config_version_name))
        }
        item(key = "other") {
            val timeZonePresets = remember { TimeZonePresetRepository.presets }
            Title(text = stringResource(R.string.title_other))
            RandomInputBox(
                state = state.batteryLevel,
                label = stringResource(R.string.other_battery_level),
                validate = { value ->
                    value.isEmpty() || (
                        value.all(Char::isDigit) &&
                            value.toIntOrNull()?.let { it in 0..100 } == true
                        )
                },
                randomGenerator = { Randoms.randomBatteryLevel().toString() },
            )
            PresetInputBox(
                state.language,
                stringResource(R.string.other_language),
                presetCatalog.languages,
            )
            PresetInputBox(
                state = state.timeZone,
                label = stringResource(R.string.other_time_zone),
                preset = timeZonePresets,
                supportingText = stringResource(R.string.other_time_zone_summary),
                randomGenerator = TimeZonePresetRepository::randomId,
            )
            ContainerSwitch(
                state.allowForceScreenshots,
                stringResource(R.string.other_allow_force_screenshots),
                supportingText = stringResource(R.string.other_allow_force_screenshots_summary),
            )
        }
        item(key = "privacy") {
            Title(text = stringResource(R.string.title_blank_pass))
            SwitchGroup {
                SwitchRow(state.passContacts, stringResource(R.string.pass_contacts))
                SwitchRow(state.passPhoto, stringResource(R.string.pass_photo))
                SwitchRow(state.passVideo, stringResource(R.string.pass_video))
                SwitchRow(state.passAudio, stringResource(R.string.pass_audio))
                SwitchRow(
                    state.passApplications,
                    stringResource(R.string.pass_applications),
                    summary = stringResource(R.string.pass_applications_summary),
                )
            }
        }
    }
}

@Composable
internal fun ConfigEditorView(
    moduleConfigState: ModuleConfigState,
    topBar: @Composable () -> Unit,
) {
    var showPresets by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf<PresetMenu?>(null) }

    val editorScroll = rememberLazyListState()
    GuisePageScaffold(topBar = topBar, isContentScrolled = { editorScroll.canScrollBackward }) { padding ->
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MiuixTheme.colorScheme.surface
        ) {
            ConfigEditorItems(moduleConfigState, editorScroll, padding) {
                menu = it
                showPresets = true
            }
        }
    }

    val active = menu ?: return
    val backdrop = LocalSceneBackdrop.current
    val isModelPicker = active.options.firstOrNull() is ModelPreset
    val mainland = remember(active) { active.options.filter { it is ModelPreset && it.mainland } }
    var mainlandOnly by remember(active) {
        mutableStateOf(isModelPicker && AppConfigKey.mmkv.decodeBool(AppConfigKey.MAINLAND_MODELS_ONLY, false))
    }
    val filtering = mainlandOnly && mainland.isNotEmpty()
    var query by remember(active) { mutableStateOf("") }
    var searching by remember(active) { mutableStateOf(false) }
    var restingHeight by remember(active) { mutableIntStateOf(0) }
    GlassBottomSheet(
        show = showPresets,
        onDismissRequest = { if (searching) searching = false else showPresets = false },
        onDismissFinished = { if (!showPresets) menu = null },
        backdrop = backdrop,
        progressiveBlur = backdrop != null,
        headerBottomContent = {
            PresetSearchBar(
                title = active.title,
                modelPicker = isModelPicker,
                hasMainland = mainland.isNotEmpty(),
                mainlandOnly = filtering,
                onToggleMainland = {
                    if (mainland.isNotEmpty()) {
                        mainlandOnly = !mainlandOnly
                        AppConfigKey.mmkv.encode(AppConfigKey.MAINLAND_MODELS_ONLY, mainlandOnly)
                    }
                },
                expanded = searching,
                query = query,
                onQueryChange = { query = it },
                onExpandedChange = { searching = it },
            )
        },
    ) { padding ->
        val key = if (searching) query else ""
        val allPresets = if (filtering) mainland else active.options
        val presets = remember(allPresets, key) {
            if (key.isBlank()) allPresets
            else allPresets.filter {
                it.label.contains(key, ignoreCase = true) ||
                    it.value.contains(key, ignoreCase = true)
            }
        }
        LazyVerticalStaggeredGrid(
            modifier = Modifier.fillMaxWidth()
                .layout { measurable, constraints ->
                    // Keep the unfiltered sheet height, respecting IME and window bounds.
                    val gridConstraints = if (searching && restingHeight > 0) {
                        val height = restingHeight.coerceIn(constraints.minHeight, constraints.maxHeight)
                        constraints.copy(minHeight = height, maxHeight = height)
                    } else constraints
                    val grid = measurable.measure(gridConstraints)
                    if (!searching) restingHeight = grid.height
                    layout(grid.width, grid.height) { grid.placeRelative(0, 0) }
                }
                .navigationBarsPadding(),
            columns = StaggeredGridCells.Fixed(2),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 6.dp,
                bottom = padding.calculateBottomPadding() + UiSpacing.Gap,
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalItemSpacing = 8.dp,
        ) {
            items(presets) { preset ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    showIndication = true,
                    onClick = {
                        active.onSelect(preset.value)
                        showPresets = false
                    },
                ) {
                    Box(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (preset is ModelPreset) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = preset.label,
                                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                                    maxLines = 1,
                                )
                                Text(
                                    text = preset.model,
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 1,
                                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                                )
                            }
                        } else {
                            Text(preset.label, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

// Same damped 400 ms geometry as GlassSearchOverlay, without its full-page scrim.
private val presetSearchEasing = Easing { t ->
    val omega = 2 * Math.PI / 0.75
    val decay = 0.98 * omega
    val frequency = sqrt(omega * omega - decay * decay)
    val phase = frequency * t
    (1 - exp(-decay * t) * (cos(phase) + decay / frequency * sin(phase))).toFloat()
}

@Composable
private fun MainlandFilterMenu(enabled: Boolean, selected: Boolean, onToggle: () -> Unit) {
    val label = stringResource(R.string.mainland_models_only)
    GlassActionMenu(
        icon = GuiseIcons.More,
        description = label,
        items = listOf(
            DropdownItem(
                text = label,
                enabled = enabled,
                selected = selected,
                onClick = if (enabled) onToggle else null,
            ),
        ),
    )
}

@Composable
private fun PresetSearchBar(
    title: String,
    modelPicker: Boolean,
    hasMainland: Boolean,
    mainlandOnly: Boolean,
    onToggleMainland: () -> Unit,
    expanded: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onExpandedChange: (Boolean) -> Unit,
) {
    val transition = updateTransition(expanded, label = "presetSearch")
    val progress by transition.animateFloat({ tween(400, easing = presetSearchEasing) }) { if (it) 1f else 0f }
    val closeAlpha by transition.animateFloat({
        tween(150, delayMillis = if (targetState) 100 else 0, easing = LinearEasing)
    }) { if (it) 1f else 0f }
    val barAlpha = rememberGlassSearchBarAlpha(expanded)
    val height = GlassSearchOverlayDefaults.BarHeight
    val topInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout)
    val colors = MiuixTheme.colorScheme
    val direction = LocalLayoutDirection.current
    val blurEnabled = isRuntimeShaderSupported()
    Box(Modifier.fillMaxWidth().height(height + GlassSearchOverlayDefaults.VerticalPadding * 2)) {
        // Deploy fades two page surfaces over the title. Fade the title instead on glass.
        Box(
            Modifier.fillMaxSize().glassSearchBarTransition(expanded) {
                val remaining = 1f - progress
                barAlpha.value * remaining * remaining
            },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                title,
                modifier = Modifier.padding(horizontal = 48.dp),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TopBarButton(
                    icon = GuiseIcons.Search,
                    description = stringResource(android.R.string.search_go),
                    onClick = { onExpandedChange(true) },
                )
                if (modelPicker) MainlandFilterMenu(hasMainland, mainlandOnly, onToggleMainland)
            }
        }
        if (!expanded && progress <= 1f / 255f) return@Box
        val focus = remember { FocusRequester() }
        val focusManager = LocalFocusManager.current
        val keyboard = LocalSoftwareKeyboardController.current
        LaunchedEffect(expanded) {
            onQueryChange("")
            if (expanded) {
                focus.requestFocus()
                keyboard?.show()
            } else {
                focusManager.clearFocus()
                keyboard?.hide()
            }
        }
        // The sheet already positions its header. Only apply Deploy's inset travel, not its padding.
        Box(
            Modifier.fillMaxSize().padding(horizontal = GlassSearchOverlayDefaults.HorizontalPadding)
                .graphicsLayer {
                    alpha = progress
                    translationY = -topInsets.getTop(this) * (1f - progress)
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                enabled = expanded,
                singleLine = true,
                textStyle = MiuixTheme.textStyles.body1.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { keyboard?.hide() }),
                modifier = Modifier.fillMaxWidth()
                    .layout { measurable, constraints ->
                        val endSpace = ((height + 10.dp).toPx() * progress).toInt()
                        val width = (constraints.maxWidth - endSpace).coerceAtLeast(0)
                        val field = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                        layout(constraints.maxWidth, field.height) { field.placeRelative(0, 0) }
                    }
                    .height(height).background(colors.surface, CircleShape).focusRequester(focus),
            ) { field ->
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(GuiseIcons.Search, null, Modifier.size(28.dp), tint = colors.onSurfaceContainerHigh)
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(stringResource(android.R.string.search_go), color = colors.onSurfaceContainerHigh)
                        }
                        field()
                    }
                    if (query.isNotEmpty()) {
                        GlassIconButton(onClick = { onQueryChange(""); focus.requestFocus() }, size = 24.dp) {
                            Icon(GuiseIcons.Close, stringResource(R.string.clear), Modifier.size(16.dp))
                        }
                    }
                }
            }
            GlassIconButton(
                modifier = Modifier.align(Alignment.CenterEnd).graphicsLayer {
                    translationX = 66.dp.toPx() * (1f - progress) * if (direction == LayoutDirection.Ltr) 1f else -1f
                    scaleX = progress
                    scaleY = progress
                    alpha = closeAlpha
                    val blur = 50f * (1f - closeAlpha)
                    renderEffect = if (blurEnabled && blur > 0.5f) BlurEffect(blur, blur, TileMode.Decal) else null
                }.background(colors.surface, CircleShape),
                onClick = { onExpandedChange(false) },
                size = height,
            ) {
                Icon(GuiseIcons.Close, stringResource(android.R.string.cancel), Modifier.size(28.dp))
            }
        }
    }
}
