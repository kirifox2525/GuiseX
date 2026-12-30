package com.houvven.guise.ui.routing

import com.houvven.guise.db.Template
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.nav.core.NavKey

@Serializable
internal sealed interface GuiseRoute : NavKey {
    @Serializable
    data object Launcher : GuiseRoute

    @Serializable
    data object Log : GuiseRoute

    @Serializable
    data object About : GuiseRoute

    @Serializable
    data object ThemeSettings : GuiseRoute

    @Serializable
    data class AppDetails(val packageName: String, val appName: String) : GuiseRoute

    @Serializable
    data object AddTemplate : GuiseRoute

    @Serializable
    data object ScanTemplateQr : GuiseRoute

    @Serializable
    data class EditTemplate(val template: Template) : GuiseRoute

    @Serializable
    data class EnableTemplate(val template: Template) : GuiseRoute
}
