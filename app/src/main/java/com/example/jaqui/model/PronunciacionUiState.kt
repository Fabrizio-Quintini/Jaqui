package com.example.jaqui.model

data class PronunciacionUiState(
    val palabras: List<Palabra> = VocabularioTransporte.palabras.shuffled(),
    val indiceActual: Int = 0,
    val escuchando: Boolean = false,
    val reconocimientoDisponible: Boolean = true,
    val permisoConcedido: Boolean = false,
    val textoReconocido: String = "",
    val mensaje: String? = null,
    val puntaje: Int = 0,
    val respondidas: Int = 0,
    val terminado: Boolean = false
)