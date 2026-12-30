package com.houvven.guise.constant

import com.tencent.mmkv.MMKV

object AppConfigKey {

    const val APP_SORT_TYPE = "app.sort.type"
    const val APP_SEARCH_BY_PACKAGE_NAME = "app.search.by.package.name"
    const val APP_REVERSE_SORT = "app.reverse.sort"
    const val MAINLAND_MODELS_ONLY = "device.mainland.only"
    const val DISPLAY_SYSTEM_APP = "display.system.app"

    const val NAV_RAIL_EXPANDED = "navigation.rail.expanded"
    const val THEME_MODE = "theme.mode"
    const val DYNAMIC_COLOR = "monet.color"
    const val CUSTOM_THEME_COLOR = "custom.theme.color"
    const val BAR_BLUR = "theme.bar.blur"
    const val NAV_BADGES = "navigation.badges"
    const val PREDICTIVE_BACK = "predictive.back"


    @JvmStatic
    val mmkv: MMKV  =  MMKV.defaultMMKV(MMKV.MULTI_PROCESS_MODE, null)
}
