package com.example.jaqui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.jaqui.data.local.JaquiDataStore
import com.example.jaqui.data.remote.ApiConfig
import com.example.jaqui.model.TarjetasUiState
import com.example.jaqui.repository.ContenidoRepository
import com.example.jaqui.repository.ContenidoRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TarjetasViewModel(
    application: Application,
    private val repository: ContenidoRepository = ContenidoRepositoryImpl(
        ApiConfig.contenidoApi,
        ApiConfig.authApi,
        JaquiDataStore(application)
    )
) : AndroidViewModel(application) {

    private val almacenamiento = JaquiDataStore(application)

    private val _estado = MutableStateFlow(TarjetasUiState(cargando = true))
    val estado: StateFlow<TarjetasUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val resultado = repository.obtenerPalabras()
            val palabras = resultado.getOrNull()?.palabras.orEmpty()
            val origen = resultado.getOrNull()?.origen ?: "sin datos"
            val guardado = almacenamiento.indiceTarjeta.first()
            val indice = if (palabras.isEmpty()) 0 else guardado.coerceIn(0, palabras.lastIndex)

            _estado.update {
                it.copy(
                    palabras = palabras,
                    origen = origen,
                    indiceActual = indice,
                    cargando = false
                )
            }
        }
    }

    fun voltearTarjeta() {
        _estado.update { it.copy(mostrarEspanol = !it.mostrarEspanol) }
    }

    fun siguiente() {
        val actual = _estado.value
        if (actual.palabras.isEmpty() || actual.indiceActual >= actual.palabras.lastIndex) return

        val nuevoIndice = actual.indiceActual + 1
        _estado.update {
            it.copy(indiceActual = nuevoIndice, mostrarEspanol = false)
        }

        viewModelScope.launch {
            almacenamiento.guardarIndiceTarjeta(nuevoIndice)
        }
    }

    fun anterior() {
        val actual = _estado.value
        if (actual.palabras.isEmpty() || actual.indiceActual <= 0) return

        val nuevoIndice = actual.indiceActual - 1
        _estado.update {
            it.copy(indiceActual = nuevoIndice, mostrarEspanol = false)
        }

        viewModelScope.launch {
            almacenamiento.guardarIndiceTarjeta(nuevoIndice)
        }
    }
}
