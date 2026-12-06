package com.example.detectorcelular.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.detectorcelular.AppPreferences
import com.example.detectorcelular.stats.StatsStore

@Composable
fun DetectorCelularApp(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var onboardingDone by remember { mutableStateOf(AppPreferences.isOnboardingDone(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    LaunchedEffect(context) {
        StatsStore.initialize(context)
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        if (onboardingDone) {
            DetectionScreen(modifier = Modifier.fillMaxSize())
        } else {
            OnboardingScreen(
                onContinue = {
                    AppPreferences.setOnboardingDone(context)
                    onboardingDone = true
                    val toRequest = (
                        AppPermissions.missingRequired(context) +
                            listOfNotNull(AppPermissions.activityIfNeeded(context))
                        ).distinct()
                    if (toRequest.isNotEmpty()) {
                        permissionLauncher.launch(toRequest.toTypedArray())
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
