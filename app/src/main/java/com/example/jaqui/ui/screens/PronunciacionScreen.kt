package com.example.jaqui.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.jaqui.viewmodel.PronunciacionViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PronunciacionScreen(
    viewModel: PronunciacionViewModel,
    onVolver: () -> Unit = {}
) {
    val estado by viewModel.estado.collectAsState()
    val context = LocalContext.current

    val disponible = remember { SpeechRecognizer.isRecognitionAvailable(context) }
    LaunchedEffect(disponible) { viewModel.onDisponibilidadReconocimiento(disponible) }

    val permisoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        viewModel.onPermisoResultado(concedido)
    }

    LaunchedEffect(Unit) {
        val concedido = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermisoResultado(concedido)
    }

    var motorTts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsListo by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val motor = TextToSpeech(context) { resultado ->
            ttsListo = resultado == TextToSpeech.SUCCESS
        }
        motorTts = motor
        onDispose {
            motor.stop()
            motor.shutdown()
            motorTts = null
            ttsListo = false
        }
    }

    val speechRecognizer = remember(disponible) {
        if (disponible) SpeechRecognizer.createSpeechRecognizer(context) else null
    }
    DisposableEffect(speechRecognizer) {
        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { viewModel.onEscuchaIniciada() }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { viewModel.onEscuchaFinalizada() }
            override fun onError(error: Int) { viewModel.onErrorReconocimiento(error) }
            override fun onResults(results: Bundle?) {
                val texto = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                viewModel.onResultadoReconocido(texto)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
        speechRecognizer?.setRecognitionListener(listener)
        onDispose { speechRecognizer?.destroy() }
    }

    fun escucharReferencia(texto: String) {
        val motor = motorTts ?: return
        if (!ttsListo) return
        motor.setLanguage(Locale.forLanguageTag("tr-TR"))
        motor.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "pronuncia-$texto")
    }

    fun iniciarEscucha() {
        val concedido = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!concedido) {
            permisoLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Di la palabra en turco")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        viewModel.onEscuchaIniciada()
        speechRecognizer?.startListening(intent)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Practicar pronunciación") },
                navigationIcon = { TextButton(onClick = onVolver) { Text("Volver") } }
            )
        }
    ) { innerPadding ->
        val palabraActual = estado.palabras.getOrNull(estado.indiceActual)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (estado.terminado || palabraActual == null) {
                Text("¡Práctica terminada! 🎉", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Puntaje: ${estado.puntaje} de ${estado.respondidas}",
                    style = MaterialTheme.typography.titleLarge
                )
                Button(onClick = viewModel::reiniciar, modifier = Modifier.fillMaxWidth()) {
                    Text("Volver a practicar")
                }
                OutlinedButton(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
                    Text("Volver al menú")
                }
                return@Column
            }

            Text(
                text = "Palabra ${estado.indiceActual + 1} de ${estado.palabras.size}",
                style = MaterialTheme.typography.titleMedium
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(palabraActual.imagen, fontSize = 56.sp)
                    Text(palabraActual.turco, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Text("Español: ${palabraActual.espanol}", style = MaterialTheme.typography.bodyLarge)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { escucharReferencia(palabraActual.turco) }, enabled = ttsListo) {
                    Text("🔊 Escuchar")
                }
                Button(
                    onClick = { iniciarEscucha() },
                    enabled = estado.reconocimientoDisponible && !estado.escuchando
                ) {
                    Text(if (estado.escuchando) "Escuchando..." else "🎤 Hablar")
                }
            }

            if (!estado.reconocimientoDisponible) {
                Text(
                    "Reconocimiento de voz no disponible en este dispositivo.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (estado.textoReconocido.isNotBlank()) {
                Text("Te entendí: \"${estado.textoReconocido}\"", style = MaterialTheme.typography.bodyLarge)
            }

            estado.mensaje?.let {
                Text(it, style = MaterialTheme.typography.titleMedium)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { iniciarEscucha() }, modifier = Modifier.weight(1f), enabled = estado.reconocimientoDisponible && !estado.escuchando) {
                    Text("Reintentar")
                }
                Button(onClick = viewModel::siguiente, modifier = Modifier.weight(1f)) {
                    Text("Siguiente")
                }
            }

            Text("Puntaje: ${estado.puntaje} / ${estado.respondidas}", style = MaterialTheme.typography.bodyMedium)
        }
    }
}