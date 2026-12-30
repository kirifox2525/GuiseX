package com.houvven.guise.ui.routing.launcher

import androidx.compose.runtime.*
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.houvven.guise.db.Template
import com.houvven.guise.module.apps.AppInfoProvider
import com.houvven.guise.ui.routing.LauncherState
import com.houvven.guise.xposed.PackageConfig
import com.houvven.guise.xposed.config.ModuleConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class Usage(val apps: Int = 0, val byTemplate: Map<String, Int> = emptyMap(), val generation: Int = 0) {
    val templates = byTemplate.values.count { it > 0 }
}

internal val LocalUsage = compositionLocalOf<Usage?> { null }

// Share the same counts with the template cards, independently of filtering and sorting.
@Composable
internal fun rememberUsage(): Usage {
    val revision by PackageConfig.configurationRevision.collectAsStateWithLifecycle()
    var generation by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        generation++
        onPauseOrDispose { }
    }
    val templates by produceState<List<Template>?>(null) {
        val state = withContext(Dispatchers.IO) { LauncherState.templates }
        snapshotFlow { state.value }.collect { value = it }
    }
    val current = templates ?: return Usage()
    val usage by produceState(Usage(), current, revision, generation) {
        value = withContext(Dispatchers.IO) {
            val enabled = ModuleConfig.getAllSaved().filter { it.enabled }
            if (enabled.isEmpty()) return@withContext Usage(0, current.associate { it.id to 0 })
            val installed = AppInfoProvider.getInstalledPackageNames()
            countUsage(current, enabled.filter { it.packageName in installed })
        }
    }
    return usage.copy(generation = generation)
}

internal fun countUsage(templates: List<Template>, enabled: List<ModuleConfig>): Usage {
    val byPackage = enabled.associateBy { it.packageName }
    val bySignature = byPackage.values.groupingBy(ModuleConfig::parameterSignature).eachCount()
    return Usage(byPackage.size, templates.associate { template ->
        val config = ModuleConfig.fromJson(template.configuration)
        val count = if (template.type == Template.Type.EXCLUSIVE) {
            val current = byPackage[template.packageName.orEmpty()]
            if (current?.hasSameParameters(config) == true) 1 else 0
        } else {
            bySignature[config.parameterSignature()] ?: 0
        }
        template.id to count
    })
}
