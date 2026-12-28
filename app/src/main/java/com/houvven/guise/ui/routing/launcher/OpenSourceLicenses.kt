package com.houvven.guise.ui.routing.launcher

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.houvven.guise.R
import com.houvven.guise.ui.components.miuix.ActionButton
import com.houvven.guise.ui.components.miuix.GuiseDialog
import com.houvven.guise.ui.components.miuix.GuiseIcons
import com.houvven.guise.ui.components.miuix.LocalSceneBackdrop
import com.houvven.guise.ui.components.miuix.PreferenceRow
import com.houvven.guise.ui.components.miuix.UiSpacing
import com.houvven.guise.ui.components.miuix.glassSheetScroll
import com.houvven.guise.util.android.IntentUtils
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class OpenSourceProject(
    val name: String,
    @StringRes val role: Int,
    val license: String,
    val projectUrl: String,
    val licenseUrl: String,
)

private const val PROJECT_GPL = "GNU GPL v3.0 or later"

private val openSourceProjects = listOf(
    OpenSourceProject(
        name = "GuiseX",
        role = R.string.open_source_role_app,
        license = PROJECT_GPL,
        projectUrl = "https://github.com/kirifox2525/GuiseX",
        licenseUrl = "https://github.com/kirifox2525/GuiseX/blob/main/LICENSE",
    ),
    OpenSourceProject(
        name = "Guise Reborn",
        role = R.string.open_source_role_upstream,
        license = PROJECT_GPL,
        projectUrl = "https://github.com/daxiaamu/Guise_Reborn",
        licenseUrl = "https://github.com/daxiaamu/Guise_Reborn/blob/main/LICENSE",
    ),
    OpenSourceProject(
        name = "AndroidX / Jetpack Compose",
        role = R.string.open_source_role_dependency,
        license = "Apache License 2.0",
        projectUrl = "https://github.com/androidx/androidx",
        licenseUrl = "https://source.android.com/docs/setup/about/licenses",
    ),
    OpenSourceProject(
        name = "Kotlin / kotlinx.coroutines / kotlinx.serialization",
        role = R.string.open_source_role_dependency,
        license = "Apache License 2.0",
        projectUrl = "https://github.com/JetBrains/kotlin",
        licenseUrl = "https://github.com/JetBrains/kotlin/blob/master/license/LICENSE.txt",
    ),
    OpenSourceProject(
        name = "libxposed API / service",
        role = R.string.open_source_role_dependency,
        license = "Apache License 2.0",
        projectUrl = "https://github.com/libxposed",
        licenseUrl = "https://github.com/libxposed/api/blob/master/LICENSE",
    ),
    OpenSourceProject(
        name = "MaterialKolor / Material Color Utilities",
        role = R.string.open_source_role_dependency,
        license = "MIT License / Apache License 2.0",
        projectUrl = "https://github.com/jordond/MaterialKolor",
        licenseUrl = "https://github.com/jordond/MaterialKolor#license",
    ),
    OpenSourceProject(
        name = "MMKV",
        role = R.string.open_source_role_dependency,
        license = "BSD 3-Clause License",
        projectUrl = "https://github.com/Tencent/MMKV",
        licenseUrl = "https://github.com/Tencent/MMKV/blob/master/LICENSE.TXT",
    ),
    OpenSourceProject(
        name = "commonmark-java",
        role = R.string.open_source_role_dependency,
        license = "BSD 2-Clause",
        projectUrl = "https://github.com/commonmark/commonmark-java",
        licenseUrl = "https://github.com/commonmark/commonmark-java/blob/main/LICENSE.txt",
    ),
    OpenSourceProject(
        name = "Miuix",
        role = R.string.open_source_role_dependency,
        license = "Apache License 2.0",
        projectUrl = "https://github.com/compose-miuix-ui/miuix",
        licenseUrl = "https://github.com/compose-miuix-ui/miuix/blob/main/LICENSE",
    ),
    OpenSourceProject(
        name = "MobileModels / MobileModels-csv",
        role = R.string.open_source_role_data,
        license = "CC BY-NC-SA 4.0",
        projectUrl = "https://github.com/KHwang9883/MobileModels",
        licenseUrl = "https://creativecommons.org/licenses/by-nc-sa/4.0/",
    ),
    OpenSourceProject(
        name = "mcc-mnc-list",
        role = R.string.open_source_role_data,
        license = "MIT License",
        projectUrl = "https://github.com/pbakondy/mcc-mnc-list",
        licenseUrl = "https://github.com/pbakondy/mcc-mnc-list/blob/master/LICENSE",
    ),
).sortedBy { it.name.lowercase() }

@Composable
internal fun OpenSourceLicensesSheet(show: Boolean, onDismiss: () -> Unit) {
    var selectedProject by remember { mutableStateOf<OpenSourceProject?>(null) }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val backdrop = LocalSceneBackdrop.current
    val useProgressiveBlur = backdrop != null

    GlassBottomSheet(
        show = show,
        backdrop = backdrop,
        progressiveBlur = useProgressiveBlur,
        scrollOffset = { scroll.value.toFloat() },
        title = stringResource(R.string.settings_open_source_licenses),
        onDismissRequest = onDismiss,
        onDismissFinished = { scope.launch { scroll.scrollTo(0) } },
    ) { insets ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .navigationBarsPadding()
                .glassSheetScroll(scroll, insets, useProgressiveBlur)
                .padding(bottom = UiSpacing.Content),
            verticalArrangement = Arrangement.spacedBy(UiSpacing.Gap),
        ) {
            Text(
                text = stringResource(R.string.settings_open_source_licenses_summary),
                modifier = Modifier.padding(horizontal = UiSpacing.Content),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                openSourceProjects.forEach { project ->
                    PreferenceRow(
                        title = project.name,
                        summary = "${stringResource(project.role)} · ${project.license}",
                        leadingContent = { Icon(GuiseIcons.SourceCode, contentDescription = null) },
                        trailingContent = { Icon(GuiseIcons.Forward, contentDescription = null) },
                        onClick = { selectedProject = project },
                    )
                }
            }
        }
    }

    selectedProject?.let { project ->
        GuiseDialog(
            onDismissRequest = { selectedProject = null },
            icon = { Icon(GuiseIcons.Document, contentDescription = null) },
            title = project.name,
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(UiSpacing.Gap)) {
                    Text(stringResource(project.role))
                    Text(
                        text = stringResource(
                            R.string.open_source_license_label,
                            project.license,
                        ),
                        style = MiuixTheme.textStyles.body1,
                    )
                    ActionButton(
                        onClick = { IntentUtils.openBrowser(project.projectUrl) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.open_source_project_homepage)) }
                    ActionButton(
                        onClick = { IntentUtils.openBrowser(project.licenseUrl) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.open_source_view_license)) }
                }
            },
            confirmButton = {
                ActionButton(onClick = { selectedProject = null }) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }
}
