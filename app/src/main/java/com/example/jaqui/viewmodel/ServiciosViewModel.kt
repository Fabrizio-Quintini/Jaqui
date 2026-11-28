package com.example.jaqui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.jaqui.data.local.JaquiDataStore
import com.example.jaqui.data.remote.ApiConfig
import com.example.jaqui.data.remote.dto.TraduccionResponse
import com.example.jaqui.repository.ContenidoRepository
import com.example.jaqui.repository.ContenidoRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ServiciosUiState(
    val cargando: Boolean = true,
    val autorizacion: String = "",
    val contenidos: String = "",
    val traduccion: TraduccionResponse? = null
)

class ServiciosViewModel(
    application: Application,
    private val repository: ContenidoRepository = ContenidoRepositoryImpl(
        ApiConfig.contenidoApi,
        ApiConfig.authApi,
        JaquiDataStore(application)
    )
) : AndroidViewModel(application) {

    private val _estado = MutableStateFlow(ServiciosUiState())
    val estado: StateFlow<ServiciosUiState> = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true) }
            val resultado = repository.estadoServicios().getOrNull()
            _estado.update {
                it.copy(
                    cargando = false,
                    autorizacion = resultado?.autorizacion ?: "sin conexión",
                    contenidos = resultado?.contenidos ?: "sin conexión",
                    traduccion = resultado?.traduccion
                )
            }
        }
    }
}
