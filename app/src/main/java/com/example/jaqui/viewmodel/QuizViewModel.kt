
package com.example.jaqui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.jaqui.data.local.JaquiDataStore
import com.example.jaqui.model.Palabra
import com.example.jaqui.model.QuizUiState
import com.example.jaqui.model.VocabularioMemoria
import com.example.jaqui.model.VocabularioTransporte
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class QuizViewModel @JvmOverloads constructor(
    application: Application,
    private val almacenamiento: JaquiDataStore = JaquiDataStore(application)
) : AndroidViewModel(application) {

    private var persistirProgreso = false

    private val palabras = (
            VocabularioTransporte.palabras +
                    VocabularioMemoria.pares.map { par ->
                        Palabra(
                            imagen = imagenPara(par.turco),
                            turco = par.turco,
                            espanol = par.espanol
                        )
                    }
            ).distinctBy { it.espanol.lowercase() }

    private val totalPreguntas = palabras.size

    private val _estado = MutableStateFlow(QuizUiState())
    val estado: StateFlow<QuizUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val sesion = almacenamiento.sesion.first()
            persistirProgreso = sesion != null
            val restaurado = if (persistirProgreso) cargarGuardado() else false
            if (!restaurado) prepararPregunta()
        }
    }

    private fun imagenPara(turco: String): String {
        return when (turco) {
            "Araba" -> "🚗"
            "Kitap" -> "📚"
            "Elma" -> "🍎"
            "Su" -> "💧"
            "Kedi" -> "🐱"
            "Köpek" -> "🐶"
            "Anne" -> "👩"
            "Baba" -> "👨"
            "Ev" -> "🏠"
            "Güneş" -> "☀️"
            else -> "🧩"
        }
    }

    private fun prepararPregunta() {
        val actual = _estado.value

        if (actual.preguntasRespondidas >= totalPreguntas) {
            _estado.update { it.copy(terminado = true) }
            return
        }

        val palabraCorrecta = palabras[actual.preguntasRespondidas]

        val incorrectas = palabras
            .filter { it.espanol != palabraCorrecta.espanol }
            .shuffled()
            .take(2)
            .map { it.espanol }

        val opciones = (incorrectas + palabraCorrecta.espanol).shuffled()

        _estado.update {
            it.copy(
                indiceActual = actual.preguntasRespondidas,
                opciones = opciones,
                respuestaSeleccionada = null,
                mensaje = null,
                terminado = false
            )
        }
        guardarSiCorresponde()
    }

    fun responder(opcion: String) {
        val actual = _estado.value

        if (actual.terminado || actual.respuestaSeleccionada != null) {
            return
        }

        val palabraCorrecta = palabras[actual.indiceActual]
        val acerto = opcion == palabraCorrecta.espanol

        _estado.update {
            it.copy(
                respuestaSeleccionada = opcion,
                mensaje = if (acerto) {
                    "¡Correcto!"
                } else {
                    "Casi. La respuesta era ${palabraCorrecta.espanol}."
                },
                puntuacion = if (acerto) {
                    it.puntuacion + 1
                } else {
                    it.puntuacion
                }
            )
        }
        guardarSiCorresponde()
    }

    fun siguientePregunta() {
        val actual = _estado.value

        if (actual.respuestaSeleccionada == null || actual.terminado) {
            return
        }

        _estado.update {
            it.copy(
                preguntasRespondidas = it.preguntasRespondidas + 1
            )
        }

        prepararPregunta()
    }

    fun reiniciar() {
        _estado.value = QuizUiState()
        prepararPregunta()
    }

    private fun guardarSiCorresponde() {
        if (!persistirProgreso) return
        val estado = _estado.value
        viewModelScope.launch {
            runCatching { almacenamiento.guardarEstadoQuiz(serializar(estado)) }
        }
    }

    private suspend fun cargarGuardado(): Boolean {
        val json = runCatching { almacenamiento.obtenerEstadoQuiz() }.getOrNull() ?: return false
        val estado = runCatching { deserializar(json) }.getOrNull() ?: return false
        if (estado.opciones.isEmpty() && !estado.terminado) return false
        _estado.value = estado
        return true
    }

    private fun serializar(estado: QuizUiState): String = JSONObject().apply {
        put("indiceActual", estado.indiceActual)
        put("opciones", JSONArray(estado.opciones))
        put("respuestaSeleccionada", estado.respuestaSeleccionada ?: JSONObject.NULL)
        put("mensaje", estado.mensaje ?: JSONObject.NULL)
        put("puntuacion", estado.puntuacion)
        put("preguntasRespondidas", estado.preguntasRespondidas)
        put("terminado", estado.terminado)
    }.toString()

    private fun deserializar(json: String): QuizUiState {
        val o = JSONObject(json)
        val opcionesJson = o.optJSONArray("opciones") ?: JSONArray()
        val opciones = (0 until opcionesJson.length()).map { opcionesJson.optString(it) }
        return QuizUiState(
            indiceActual = o.optInt("indiceActual"),
            opciones = opciones,
            respuestaSeleccionada = if (o.isNull("respuestaSeleccionada")) null else o.optString("respuestaSeleccionada"),
            mensaje = if (o.isNull("mensaje")) null else o.optString("mensaje"),
            puntuacion = o.optInt("puntuacion"),
            preguntasRespondidas = o.optInt("preguntasRespondidas"),
            terminado = o.optBoolean("terminado")
        )
    }

    fun obtenerImagen(): String {
        return palabras[_estado.value.indiceActual].imagen
    }

    fun obtenerPalabraTurca(): String {
        return palabras[_estado.value.indiceActual].turco
    }

    fun obtenerTotalPreguntas(): Int {
        return totalPreguntas
    }
}
