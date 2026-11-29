
package com.example.jaqui.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.jaqui.viewmodel.QuizViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    viewModel: QuizViewModel = viewModel(),
    onVolver: () -> Unit = {}
) {
    val estado by viewModel.estado.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cuestionario") },
                navigationIcon = {
                    TextButton(onClick = onVolver) { Text("Volver") }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!estado.terminado) {
                Text(text = "Pregunta ${estado.indiceActual + 1} de ${viewModel.obtenerTotalPreguntas()}")
                Text(text = viewModel.obtenerImagen(), style = MaterialTheme.typography.displayLarge)
                Text(
                    text = "¿Qué significa \"${viewModel.obtenerPalabraTurca()}\"?",
                    style = MaterialTheme.typography.titleLarge
                )

                estado.opciones.forEach { opcion ->
                    Button(
                        onClick = { viewModel.responder(opcion) },
                        enabled = estado.respuestaSeleccionada == null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = opcion)
                    }
                }

                estado.mensaje?.let { mensaje ->
                    Text(text = mensaje, style = MaterialTheme.typography.titleMedium)
                }

                if (estado.respuestaSeleccionada != null) {
                    Button(
                        onClick = { viewModel.siguientePregunta() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (estado.preguntasRespondidas + 1 < viewModel.obtenerTotalPreguntas()) {
                                "Siguiente pregunta"
                            } else {
                                "Ver resultado"
                            }
                        )
                    }
                }

                Text(text = "Puntuación: ${estado.puntuacion}")
            } else {
                Text(text = "¡Cuestionario terminado! 🎉", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Tu puntuación: ${estado.puntuacion} de ${viewModel.obtenerTotalPreguntas()}",
                    style = MaterialTheme.typography.titleLarge
                )
                Button(onClick = { viewModel.reiniciar() }, modifier = Modifier.fillMaxWidth()) {
                    Text(text = "Volver a jugar")
                }
                OutlinedButton(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
                    Text(text = "Volver al menú")
                }
            }
        }
    }
}
