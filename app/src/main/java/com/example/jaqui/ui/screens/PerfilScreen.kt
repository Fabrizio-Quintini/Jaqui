package com.example.jaqui.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.jaqui.data.local.SesionUsuario
import com.example.jaqui.model.VocabularioTransporte

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerfilScreen(
    sesion: SesionUsuario?,
    indiceTarjeta: Int,
    onVolver: () -> Unit = {},
    onLoginClick: () -> Unit = {},
    onRegistroClick: () -> Unit = {},
    onCerrarSesion: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi perfil") },
                navigationIcon = { TextButton(onClick = onVolver) { Text("Volver") } }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (sesion != null) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Cuenta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Nombre: ${sesion.nombre}")
                        Text("Correo: ${sesion.correo}")
                        Text("Tipo: Usuario registrado")
                    }
                }
            } else {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Modo invitado", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Estás usando Jaqui sin una cuenta. Regístrate para guardar tu perfil.")
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(onClick = onLoginClick, modifier = Modifier.fillMaxWidth()) { Text("Iniciar sesión") }
                        OutlinedButton(onClick = onRegistroClick, modifier = Modifier.fillMaxWidth()) { Text("Registrarse") }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Estadísticas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val total = VocabularioTransporte.palabras.size
                    val vista = (indiceTarjeta + 1).coerceAtMost(total)
                    Text("Progreso en tarjetas: $vista / $total")
                    Text("Palabras en catálogo: $total")
                    Text("Juegos disponibles: 4")
                }
            }

            if (sesion != null) {
                Spacer(modifier = Modifier.weight(1f))
                OutlinedButton(onClick = onCerrarSesion, modifier = Modifier.fillMaxWidth()) {
                    Text("Cerrar sesión")
                }
            }
        }
    }
}