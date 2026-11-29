package com.example.jaqui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.jaqui.data.local.JaquiDataStore
import com.example.jaqui.data.local.SesionUsuario
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SessionViewModel(application: Application) : AndroidViewModel(application) {

    private val almacenamiento = JaquiDataStore(application)

    val sesion: StateFlow<SesionUsuario?> = almacenamiento.sesion
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val indiceTarjeta: StateFlow<Int> = almacenamiento.indiceTarjeta
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun cerrarSesion() {
        viewModelScope.launch {
            almacenamiento.cerrarSesion()
        }
    }
}