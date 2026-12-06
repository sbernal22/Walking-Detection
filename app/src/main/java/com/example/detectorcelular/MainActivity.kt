package com.example.detectorcelular

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.detectorcelular.ui.DetectorCelularApp
import com.example.detectorcelular.ui.theme.DetectorCelularTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DetectorCelularTheme {
                DetectorCelularApp(modifier = Modifier.fillMaxSize())
            }
        }
    }
}
