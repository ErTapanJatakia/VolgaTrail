package com.volgatrail.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.volgatrail.app.ui.VolgaTrailApp
import com.volgatrail.app.ui.state.VolgaTrailViewModel
import com.volgatrail.app.ui.theme.AppearanceMode
import com.volgatrail.app.ui.theme.VolgaTrailTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val viewModel = ViewModelProvider(
            this,
            VolgaTrailViewModel.Factory(applicationContext)
        )[VolgaTrailViewModel::class.java]

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val isDark = when (state.appearanceMode) {
                AppearanceMode.SYSTEM -> isSystemInDarkTheme()
                AppearanceMode.LIGHT -> false
                AppearanceMode.DARK -> true
            }
            val view = LocalView.current
            LaunchedEffect(isDark) {
                val window = this@MainActivity.window
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }

            val effectiveReducedMotion = state.accessibilitySettings.reducedMotion ||
                com.volgatrail.app.ui.components.isReducedMotionEnabled(applicationContext)

            VolgaTrailTheme(
                themeId = state.themeId,
                appearanceMode = state.appearanceMode,
                accessibilitySettings = state.accessibilitySettings,
                effectiveReducedMotion = effectiveReducedMotion
            ) {
                VolgaTrailApp(viewModel = viewModel)
            }
        }
    }
}
