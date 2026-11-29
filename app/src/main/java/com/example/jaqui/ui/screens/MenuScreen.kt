package com.example.jaqui.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaqui.data.local.SesionUsuario

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuScreen(
    modifier: Modifier = Modifier,
    sesion: SesionUsuario? = null,
    onTarjetasClick: () -> Unit = {},
    onQuizClick: () -> Unit = {},
    onMemoriaClick: () -> Unit = {},
    onPronunciacionClick: () -> Unit = {},
    onPostsClick: () -> Unit = {},
    onPerfilClick: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Jaqui") },
                actions = {
                    val etiqueta = sesion?.nombre?.substringBefore(" ")?.take(12) ?: "Invitado"
                    TextButton(onClick = onPerfilClick) {
                        Text("👤 $etiqueta")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = modifier.fillMaxSize().padding(innerPadding),
            verticalArrangement = Arrangement.spacedBy(
                12.dp,
                Alignment.CenterVertically
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                text = "Menu Principal",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (sesion != null) "Hola, ${sesion.nombre}. ¿Qué quieres practicar?" else "¿Qué quieres practicar?"
            )
            Button(
                onClick = onTarjetasClick
            ) {
                Text(text = "Tarjetas de vocabulario")
            }

            Button(
                onClick = onQuizClick
            ) {
                Text(text = "Cuestionario")
            }

            Button(
                onClick = onMemoriaClick
            ) {
                Text(text = "Memorice")
            }

            Button(
                onClick = onPronunciacionClick
            ) {
                Text(text = "Practicar pronunciación")
            }

            Button(
                onClick = onPostsClick
            ) {
                Text(text = "Ver posts (API pública)")
            }
        }
    }
}
