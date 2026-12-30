package com.houvven.guise.ui

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.houvven.guise.ui.components.miuix.GlassMenuHost
import com.houvven.guise.ui.routing.NavigationRoute
import com.houvven.guise.ui.theme.GuiseTheme
import com.houvven.guise.update.AppUpdateHost
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.MiuixPopupHost
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.theme.MiuixTheme

class MainActivity : ComponentActivity() {
    private fun Context.languagePrefs() = getSharedPreferences("ui_language", MODE_PRIVATE)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        if (Build.VERSION.SDK_INT < 33) {
            val tag = newBase.languagePrefs().getString("tag", "").orEmpty()
            if (tag.isNotEmpty()) {
                applyOverrideConfiguration(Configuration().apply { setLocales(LocaleList.forLanguageTags(tag)) })
            }
        }
    }

    val appLanguage: String
        get() = if (Build.VERSION.SDK_INT >= 33) {
            getSystemService(LocaleManager::class.java).applicationLocales.get(0)?.let { locale ->
                when {
                    locale.language != "zh" -> locale.language
                    locale.country == "HK" -> "zh-HK"
                    locale.country == "TW" || locale.script == "Hant" -> "zh-TW"
                    else -> "zh"
                }
            }.orEmpty()
        } else {
            languagePrefs().getString("tag", "").orEmpty()
        }

    fun changeLanguage(tag: String) {
        if (tag == appLanguage) return
        if (Build.VERSION.SDK_INT >= 33) {
            getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(tag)
        } else {
            languagePrefs().edit().putString("tag", tag).apply()
            recreate()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Android 12+ adds a platform splash exit animation after the first app frame.
        // Removing it immediately keeps the transition as short as the actual startup work.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }
        enableEdgeToEdge()
        setContent {
            GuiseTheme {
                Scaffold(
                    contentWindowInsets = WindowInsets(0),
                    // Sheet actions need a menu layer above the root dialog scrim.
                    popupHost = {
                        GlassMenuHost(backgroundColor = androidx.compose.ui.graphics.Color.Transparent) {
                            MiuixPopupHost()
                        }
                    },
                    snackbarHost = {
                        SnackbarHost(
                            state = GlobalSnackbarHost.state,
                            modifier = Modifier.padding(bottom = 80.dp),
                        )
                    }
                ) {
                    Surface(
                        color = MiuixTheme.colorScheme.surface,
                        modifier = Modifier.padding(
                            top = it.calculateTopPadding(), bottom = it.calculateBottomPadding()
                        )
                    ) {
                        GlassMenuHost(overlay = { AppUpdateHost() }) { NavigationRoute() }
                    }
                }
            }
        }
    }
}
