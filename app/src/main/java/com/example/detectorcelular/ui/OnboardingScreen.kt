package com.example.detectorcelular.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun OnboardingScreen(
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(
            "Antes de empezar",
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            "La app te avisa si miras el celular mientras caminas.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Card {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("Qué necesita", style = MaterialTheme.typography.titleMedium)
                PermissionExplanation(
                    title = "Cámara",
                    text = "Se usa solo para comprobar si estás mirando la pantalla. " +
                        "Las imágenes se procesan en el teléfono y no se guardan.",
                )
                PermissionExplanation(
                    title = "Notificaciones",
                    text = "Muestran que la detección está activa y te envían el aviso.",
                )
                PermissionExplanation(
                    title = "Actividad",
                    text = "Solo si tu teléfono lo admite, para contar pasos con mayor precisión. " +
                        "Si no está disponible, se usa el acelerómetro.",
                )
            }
        }

        Text(
            "No se envían imágenes ni datos a internet.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(4.dp))
        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        ) {
            Text("Entendido, continuar")
        }
    }
}

@Composable
private fun PermissionExplanation(title: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
