package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.presentation.navigation.AppStartState
import com.example.presentation.navigation.HomeRoute
import com.example.presentation.navigation.MainViewModel
import com.example.presentation.navigation.OnboardingRoute
import com.example.presentation.navigation.PengingatSholatNavHost
import com.example.ui.theme.PengingatSholatTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            PengingatSholatTheme {
                val startState by mainViewModel.startState.collectAsStateWithLifecycle()

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    when (startState) {
                        AppStartState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        }

                        AppStartState.Onboarding,
                        AppStartState.Home,
                        -> {
                            val initialDestination: Any = remember {
                                if (startState == AppStartState.Home) {
                                    HomeRoute
                                } else {
                                    OnboardingRoute(isEditingLocation = false)
                                }
                            }
                            PengingatSholatNavHost(startDestination = initialDestination)
                        }
                    }
                }
            }
        }
    }
}
