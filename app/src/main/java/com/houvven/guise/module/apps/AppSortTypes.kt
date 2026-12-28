package com.houvven.guise.module.apps

import androidx.annotation.StringRes
import com.houvven.guise.R

enum class AppSortTypes(@StringRes val labelRes: Int) {
    NAME(R.string.apps_order_by_name),
    PACKAGE_NAME(R.string.apps_order_by_package_name),
    INSTALL_TIME(R.string.apps_order_by_install_time),
    UPDATE_TIME(R.string.apps_order_by_update_time)
}