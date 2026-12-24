package com.financas.convx

import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import com.financas.convx.data.FinanceStorage
import com.financas.convx.ui.FinancasApp
import com.financas.convx.ui.theme.FinancasConvxTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        val storage = FinanceStorage(applicationContext)
        setContent {
            var settings by remember { mutableStateOf(storage.loadSettings()) }
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !settings.isDark
                controller.isAppearanceLightNavigationBars = !settings.isDark
            }
            FinancasConvxTheme(
                isDark = settings.isDark,
                accentPreset = settings.accent
            ) {
                FinancasApp(
                    storage = storage,
                    settings = settings,
                    onUpdateSettings = { updated ->
                        settings = updated
                        storage.saveSettings(updated)
                    }
                )
            }
        }
    }
}
