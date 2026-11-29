package com.example.jaqui.data.remote.dto

import androidx.annotation.Keep

/** Respuesta normalizada que consume la app para mostrar una traducción. */
@Keep
data class TraduccionResponse(
    val turco: String,
    val espanol: String,
    val imagen: String,
    val fuente: String,
    val proveedor: String? = null,
    val aviso: String? = null
)

/** Respuesta de MyMemory: https://api.mymemory.translated.net/get */
@Keep
data class MyMemoryResponse(
    val responseData: MyMemoryData? = null
)

@Keep
data class MyMemoryData(
    val translatedText: String? = null
)
