package com.houvven.guise.ui

import com.houvven.guise.BuildConfig

internal val appVersionLabel = "v${BuildConfig.VERSION_NAME.removePrefix("v")} (${BuildConfig.VERSION_CODE})"
