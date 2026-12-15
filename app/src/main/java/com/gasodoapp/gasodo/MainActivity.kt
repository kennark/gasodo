package com.gasodoapp.gasodo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gasodoapp.gasodo.feature.navigation.AppNavHost
import com.gasodoapp.gasodo.ui.theme.GasodoTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val darkTheme = themeMode.isDarkTheme()
            val useDynamicTheme by viewModel.useDynamicTheme.collectAsStateWithLifecycle()
            val onboardingRequired by viewModel.onboardingRequired.collectAsStateWithLifecycle()

            // enableEdgeToEdge only looks at the platform theme, so an in-app override would
            // otherwise leave the system bar icons with the wrong contrast.
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }

            GasodoTheme(
                darkTheme = darkTheme,
                useDynamicTheme = useDynamicTheme
            ) {
                Surface(Modifier.fillMaxSize()) {
                    when (val required = onboardingRequired) {
                        // Preferences and the car list are still being read. Rendering an empty surface
                        // in the theme's background colour avoids flashing the main screen first.
                        null -> Unit

                        else -> {
                            // The NavHost builds its graph, and thereby its start destination, once.
                            // Finishing onboarding writes the stored flag right afterwards, so the
                            // resolved value is frozen here to keep the graph stable.
                            val startWithOnboarding = rememberSaveable { required }
                            AppNavHost(startWithOnboarding = startWithOnboarding)
                        }
                    }
                }
            }
        }
    }
}
