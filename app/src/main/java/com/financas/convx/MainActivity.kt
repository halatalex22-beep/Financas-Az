package com.financas.convx

import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import com.financas.convx.data.FinanceStorage
import com.financas.convx.notifications.DueReminderManager
import com.financas.convx.ui.FinancasApp
import com.financas.convx.ui.theme.FinancasConvxTheme

class MainActivity : FragmentActivity() {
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
        val initialSettings = storage.loadSettings()
        val launchAction = intent?.action
        if (initialSettings.dueRemindersEnabled) {
            DueReminderManager.scheduleDailyCheck(applicationContext)
        }

        setContent {
            var settings by remember { mutableStateOf(initialSettings) }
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
                        if (updated.dueRemindersEnabled) {
                            DueReminderManager.scheduleDailyCheck(applicationContext)
                        } else {
                            DueReminderManager.cancelDailyCheck(applicationContext)
                        }
                    },
                    onRequestBiometricAuth = { onSuccess, onError ->
                        authenticateBiometric(onSuccess, onError)
                    },
                    initialAction = launchAction
                )
            }
        }
    }

    fun canUseBiometric(): Boolean {
        val manager = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        return manager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun authenticateBiometric(
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!canUseBiometric()) {
            onSuccess()
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    onError(errString.toString())
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Desbloquear Finanças Az")
            .setSubtitle("Use sua digital, rosto ou senha do aparelho")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
        prompt.authenticate(promptInfo)
    }
}
