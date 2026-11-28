package com.example.jaqui.data.remote.dto

import androidx.annotation.Keep

@Keep
data class RegisterRequest(
    val nombre: String,
    val correo: String,
    val password: String
)

@Keep
data class LoginRequest(
    val correo: String,
    val password: String
)

@Keep
data class CuentaResponse(
    val correo: String,
    val nombre: String,
    val mensaje: String? = null
)

@Keep
data class ApiError(
    val error: String? = null,
    val detalle: String? = null
)

@Keep
data class PalabraRemote(
    val turco: String,
    val espanol: String,
    val imagen: String
)

@Keep
data class TraduccionResponse(
    val turco: String,
    val espanol: String,
    val imagen: String,
    val fuente: String,
    val proveedor: String? = null,
    val aviso: String? = null
)

@Keep
data class HealthResponse(
    val servicio: String,
    val estado: String
)
