package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import com.example.ui.LoanViewModel
import com.example.ui.LoanViewModelFactory
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.BiometricHelper
import com.example.util.Localization

class MainActivity : FragmentActivity() {
    
    // Instantiate ViewModel with centralized application factory
    private val viewModel: LoanViewModel by viewModels {
        LoanViewModelFactory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val isDarkFlowState by viewModel.isDarkMode.collectAsState()
            val currentLang by viewModel.currentLanguage.collectAsState()

            MyApplicationTheme(
                darkTheme = isDarkFlowState
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    HomeScreen(viewModel = viewModel)
                }
            }
        }

        // Trigger biometrics authentication popup on startup if enabled
        triggerBiometricLockCheck()
    }

    override fun onResume() {
        super.onResume()
        // Ensure locking whenever activity is resumed/restored if biometric is turned on
        triggerBiometricLockCheck()
    }

    private fun triggerBiometricLockCheck() {
        if (viewModel.isBiometricEnabled.value) {
            viewModel.lockApp() // Put app into locked visual state first
            
            if (BiometricHelper.isBiometricAvailable(this)) {
                BiometricHelper.showBiometricPrompt(
                    activity = this,
                    title = Localization.get("authenticate", viewModel.currentLanguage.value),
                    subtitle = Localization.get("auth_reason", viewModel.currentLanguage.value),
                    onSuccess = {
                        viewModel.unlockApp()
                    },
                    onError = {
                        // Keeps screen visually locked until authentication succeeds
                    }
                )
            } else {
                viewModel.unlockApp() // System fallback if device lost biometrics support
            }
        }
    }
}
