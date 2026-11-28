package com.example.jaqui.model

data class TarjetasUiState(
    val palabras: List<Palabra> = emptyList(),
    val origen: String = "",
    val cargando: Boolean = true,
    val indiceActual: Int = 0,
    val mostrarEspanol: Boolean = false
)
