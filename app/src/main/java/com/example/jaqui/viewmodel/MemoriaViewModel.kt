package com.example.jaqui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.jaqui.data.local.JaquiDataStore
import com.example.jaqui.model.CartaMemoria
import com.example.jaqui.model.Idioma
import com.example.jaqui.model.MemoriaUiState
import com.example.jaqui.model.VocabularioMemoria
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class MemoriaViewModel @JvmOverloads constructor(
    application: Application,
    private val almacenamiento: JaquiDataStore = JaquiDataStore(application)
) : AndroidViewModel(application) {

    private var persistirProgreso = false

    private val _estado = MutableStateFlow(MemoriaUiState())
    val estado: StateFlow<MemoriaUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val sesion = almacenamiento.sesion.first()
            persistirProgreso = sesion != null
            val restaurado = if (persistirProgreso) cargarGuardado() else false
            if (!restaurado) reiniciar()
        }
    }

    fun reiniciar() {
        val cartas = mutableListOf<CartaMemoria>()
        var id = 0
        VocabularioMemoria.pares.forEachIndexed { indice, par ->
            cartas += CartaMemoria(id = id++, parId = indice, texto = par.turco, idioma = Idioma.TURCO)
            cartas += CartaMemoria(id = id++, parId = indice, texto = par.espanol, idioma = Idioma.ESPANOL)
        }
        _estado.value = MemoriaUiState(
            cartas = cartas.shuffled(),
            totalPares = VocabularioMemoria.pares.size,
            inicioMillis = System.currentTimeMillis()
        )
        guardarSiCorresponde()
    }

    fun onCartaClick(cartaId: Int) {
        val actual = _estado.value
        if (actual.bloqueado) return

        val carta = actual.cartas.firstOrNull { it.id == cartaId } ?: return
        if (carta.revelada || carta.emparejada) return

        val cartasConRevelada = actual.cartas.map {
            if (it.id == cartaId) it.copy(revelada = true) else it
        }

        val primeraId = actual.primeraId
        if (primeraId == null) {
            _estado.value = actual.copy(cartas = cartasConRevelada, primeraId = cartaId)
            guardarSiCorresponde()
            return
        }

        val primera = cartasConRevelada.first { it.id == primeraId }
        if (primera.parId == carta.parId) {
            val nuevas = cartasConRevelada.map {
                if (it.id == primeraId || it.id == cartaId) {
                    it.copy(revelada = false, emparejada = true)
                } else {
                    it
                }
            }
            val aciertos = actual.aciertos + 1
            val terminado = aciertos == actual.totalPares
            val tiempoFinal = if (terminado) {
                (System.currentTimeMillis() - actual.inicioMillis) / 1000
            } else {
                actual.tiempoFinalSegundos
            }
            _estado.value = actual.copy(
                cartas = nuevas,
                primeraId = null,
                aciertos = aciertos,
                terminado = terminado,
                tiempoFinalSegundos = tiempoFinal,
                mensaje = if (terminado) {
                    "¡Ganaste! Emparejaste todas las tarjetas."
                } else {
                    "¡Correcto! ${primera.texto} = ${carta.texto}"
                },
                mensajeId = actual.mensajeId + 1
            )
            guardarSiCorresponde()
        } else {
            _estado.value = actual.copy(
                cartas = cartasConRevelada,
                bloqueado = true
            )
            guardarSiCorresponde()
            viewModelScope.launch {
                delay(900)
                _estado.update { estado ->
                    estado.copy(
                        cartas = estado.cartas.map {
                            if (it.id == primeraId || it.id == cartaId) {
                                it.copy(revelada = false)
                            } else {
                                it
                            }
                        },
                        primeraId = null,
                        bloqueado = false
                    )
                }
                guardarSiCorresponde()
            }
        }
    }

    fun onMensajeMostrado() {
        _estado.update { it.copy(mensaje = null) }
    }

    private fun guardarSiCorresponde() {
        if (!persistirProgreso) return
        val estado = _estado.value
        viewModelScope.launch {
            runCatching { almacenamiento.guardarEstadoMemoria(serializar(estado)) }
        }
    }

    private suspend fun cargarGuardado(): Boolean {
        val json = runCatching { almacenamiento.obtenerEstadoMemoria() }.getOrNull() ?: return false
        val estado = runCatching { deserializar(json) }.getOrNull() ?: return false
        if (estado.cartas.isEmpty()) return false
        _estado.value = estado.copy(bloqueado = false, primeraId = null, cartas = estado.cartas.map {
            if (it.revelada && !it.emparejada) it.copy(revelada = false) else it
        })
        return true
    }

    private fun serializar(estado: MemoriaUiState): String = JSONObject().apply {
        put("cartas", JSONArray().apply {
            estado.cartas.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id); put("parId", c.parId); put("texto", c.texto)
                    put("idioma", c.idioma.name); put("revelada", c.revelada); put("emparejada", c.emparejada)
                })
            }
        })
        put("primeraId", estado.primeraId ?: JSONObject.NULL)
        put("aciertos", estado.aciertos)
        put("totalPares", estado.totalPares)
        put("terminado", estado.terminado)
        put("inicioMillis", estado.inicioMillis)
        put("tiempoFinalSegundos", estado.tiempoFinalSegundos ?: JSONObject.NULL)
    }.toString()

    private fun deserializar(json: String): MemoriaUiState {
        val o = JSONObject(json)
        val arr = o.optJSONArray("cartas") ?: JSONArray()
        val cartas = (0 until arr.length()).map { i ->
            val c = arr.getJSONObject(i)
            CartaMemoria(
                id = c.optInt("id"),
                parId = c.optInt("parId"),
                texto = c.optString("texto"),
                idioma = runCatching { Idioma.valueOf(c.optString("idioma")) }.getOrDefault(Idioma.ESPANOL),
                revelada = c.optBoolean("revelada"),
                emparejada = c.optBoolean("emparejada")
            )
        }
        return MemoriaUiState(
            cartas = cartas,
            primeraId = if (o.isNull("primeraId")) null else o.optInt("primeraId"),
            aciertos = o.optInt("aciertos"),
            totalPares = o.optInt("totalPares"),
            terminado = o.optBoolean("terminado"),
            inicioMillis = o.optLong("inicioMillis"),
            tiempoFinalSegundos = if (o.isNull("tiempoFinalSegundos")) null else o.optLong("tiempoFinalSegundos")
        )
    }
}
