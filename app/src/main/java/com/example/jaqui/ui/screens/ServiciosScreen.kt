package com.example.jaqui.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.jaqui.viewmodel.ServiciosViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiciosScreen(
    modifier: Modifier = Modifier,
    viewModel: ServiciosViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsState()

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text("Microservicios") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Jaqui consume dos servicios propios y una API externa",
                style = MaterialTheme.typography.titleMedium
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("auth-service (puerto 8080)", style = MaterialTheme.typography.titleSmall)
                    Text("Estado: ${estado.autorizacion}")
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("contenido-service (puerto 8081)", style = MaterialTheme.typography.titleSmall)
                    Text("Estado: ${estado.contenidos}")
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("API externa de traducción", style = MaterialTheme.typography.titleSmall)
                    val traduccion = estado.traduccion
                    if (traduccion != null) {
                        Text("${traduccion.turco} → ${traduccion.espanol}")
                        Text("Origen: ${traduccion.fuente}")
                        Text("Proveedor: ${traduccion.proveedor ?: "—"}")
                    } else {
                        Text("Sin datos (los servicios no están disponibles)")
                    }
                }
            }

            Button(
                onClick = { viewModel.cargar() },
                enabled = !estado.cargando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (estado.cargando) "Consultando..." else "Volver a consultar")
            }
        }
    }
}
