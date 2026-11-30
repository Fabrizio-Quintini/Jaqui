package com.example.jaqui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.jaqui.data.local.JaquiDataStore
import com.example.jaqui.model.PronunciacionUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale

class PronunciacionViewModel @JvmOverloads constructor(
    application: Application,
    private val almacenamiento: JaquiDataStore = JaquiDataStore(application)
) : AndroidViewModel(application) {

    private var persistirProgreso = false

    private val _estado = MutableStateFlow(PronunciacionUiState())
    val estado: StateFlow<PronunciacionUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val sesion = almacenamiento.sesion.first()
            persistirProgreso = sesion != null
            if (persistirProgreso) cargarGuardado()
        }
    }

    fun onPermisoResultado(concedido: Boolean) {
        _estado.update {
            it.copy(
                permisoConcedido = concedido,
                mensaje = if (concedido) null else "Se necesita permiso de micrófono para practicar pronunciación"
            )
        }
    }

    fun onDisponibilidadReconocimiento(disponible: Boolean) {
        _estado.update {
            it.copy(
                reconocimientoDisponible = disponible,
                mensaje = if (disponible) it.mensaje else "El reconocimiento de voz no está disponible en este dispositivo"
            )
        }
    }

    fun onEscuchaIniciada() {
        _estado.update { it.copy(escuchando = true, mensaje = "Escuchando...", textoReconocido = "") }
    }

    fun onEscuchaFinalizada() {
        _estado.update { it.copy(escuchando = false) }
    }

    fun onErrorReconocimiento(codigo: Int) {
        val mensaje = when (codigo) {
            7 -> "No se escuchó nada. Intenta de nuevo."
            6 -> "No hay permiso de micrófono."
            9 -> "Permiso de micrófono insuficiente."
            1, 2, 4 -> "Problema de red o servidor de voz. Revisa tu conexión."
            else -> "No pude reconocerte (código $codigo). Intenta de nuevo."
        }
        _estado.update { it.copy(escuchando = false, mensaje = mensaje) }
    }

    fun onResultadoReconocido(texto: String) {
        val actual = _estado.value
        if (actual.terminado || actual.palabras.isEmpty()) return
        val objetivo = actual.palabras[actual.indiceActual].turco
        val resultado = evaluarPronunciacion(objetivo, texto)

        _estado.update {
            it.copy(
                escuchando = false,
                textoReconocido = texto,
                respondidas = it.respondidas + 1,
                puntaje = it.puntaje + if (resultado.correcto) 1 else 0,
                mensaje = resultado.mensaje
            )
        }
        guardarSiCorresponde()
    }

    fun siguiente() {
        val actual = _estado.value
        if (actual.palabras.isEmpty()) return
        val siguienteIndice = actual.indiceActual + 1
        if (siguienteIndice >= actual.palabras.size) {
            _estado.update { it.copy(terminado = true, escuchando = false) }
        } else {
            _estado.update {
                it.copy(
                    indiceActual = siguienteIndice,
                    escuchando = false,
                    textoReconocido = "",
                    mensaje = null
                )
            }
        }
        guardarSiCorresponde()
    }

    fun reiniciar() {
        _estado.value = PronunciacionUiState(
            reconocimientoDisponible = _estado.value.reconocimientoDisponible,
            permisoConcedido = _estado.value.permisoConcedido
        )
        guardarSiCorresponde()
    }

    private fun guardarSiCorresponde() {
        if (!persistirProgreso) return
        val e = _estado.value
        viewModelScope.launch {
            runCatching {
                almacenamiento.guardarEstadoPronunciacion(
                    JSONObject().apply {
                        put("indiceActual", e.indiceActual)
                        put("puntaje", e.puntaje)
                        put("respondidas", e.respondidas)
                        put("terminado", e.terminado)
                    }.toString()
                )
            }
        }
    }

    private suspend fun cargarGuardado() {
        val json = runCatching { almacenamiento.obtenerEstadoPronunciacion() }.getOrNull() ?: return
        val o = runCatching { JSONObject(json) }.getOrNull() ?: return
        val indice = o.optInt("indiceActual", 0)
        _estado.update {
            val maxIndice = (it.palabras.size - 1).coerceAtLeast(0)
            it.copy(
                indiceActual = indice.coerceIn(0, maxIndice),
                puntaje = o.optInt("puntaje", 0),
                respondidas = o.optInt("respondidas", 0),
                terminado = o.optBoolean("terminado", false)
            )
        }
    }

    internal fun evaluarPronunciacion(objetivo: String, reconocido: String): ResultadoPronunciacion {
        val o = normalizar(objetivo)
        val r = normalizar(reconocido)
        if (r.isBlank()) return ResultadoPronunciacion(false, "No se reconoció voz. Intenta de nuevo.")
        if (o == r) return ResultadoPronunciacion(true, "¡Correcto! Se entendió \"$objetivo\".")
        if (r.contains(o) || o.contains(r)) {
            return ResultadoPronunciacion(true, "¡Muy bien! Te entendí como \"$reconocido\".")
        }
        val distancia = levenshtein(o, r)
        if (distancia <= 1 && o.length >= 4) {
            return ResultadoPronunciacion(true, "¡Casi perfecto! Te entendí como \"$reconocido\".")
        }
        return ResultadoPronunciacion(false, "Te entendí \"$reconocido\". Intenta pronunciar \"$objetivo\".")
    }

    internal fun normalizar(texto: String): String {
        val lower = texto.lowercase(Locale.forLanguageTag("tr-TR")).trim()
        val sinAcentosCombinados = Normalizer.normalize(lower, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
        return sinAcentosCombinados.replace(Regex("[^\\p{L}\\p{N}\\s]"), "").replace(Regex("\\s+"), " ")
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in a.indices) {
            curr[0] = i + 1
            for (j in b.indices) {
                val cost = if (a[i] == b[j]) 0 else 1
                curr[j + 1] = minOf(curr[j] + 1, prev[j + 1] + 1, prev[j] + cost)
            }
            prev.indices.forEach { prev[it] = curr[it] }
        }
        return curr[b.length]
    }

    internal data class ResultadoPronunciacion(val correcto: Boolean, val mensaje: String)
}