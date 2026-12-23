package com.financas.convx

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.financas.convx.ui.FinancasApp
import com.financas.convx.ui.theme.FinancasConvxTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FinancasConvxTheme {
                FinancasApp()
            }
        }
    }
}
