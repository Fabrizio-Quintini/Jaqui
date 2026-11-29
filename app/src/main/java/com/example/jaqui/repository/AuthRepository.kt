package com.example.jaqui.repository

import com.example.jaqui.data.local.JaquiDataStore

data class SesionAuth(val nombre: String, val correo: String)

interface AuthRepository {
    suspend fun registrar(nombre: String, correo: String, password: String): Result<SesionAuth>
    suspend fun verificarCredenciales(correo: String, password: String): Result<SesionAuth>
}

/**
 * Autenticación local sobre DataStore: no hay servidor propio ni red involucrada.
 * El ViewModel mantiene las mismas validaciones de formulario de siempre.
 */
class AuthRepositoryImpl(
    private val almacenamiento: JaquiDataStore
) : AuthRepository {

    override suspend fun registrar(
        nombre: String,
        correo: String,
        password: String
    ): Result<SesionAuth> = try {
        if (almacenamiento.usuarioExiste(correo)) {
            Result.failure(IllegalStateException("El correo ya está registrado. Inicia sesión."))
        } else {
            almacenamiento.guardarUsuario(nombre, correo, password)
            almacenamiento.guardarSesion(nombre, correo)
            Result.success(SesionAuth(nombre = nombre, correo = correo))
        }
    } catch (e: Exception) {
        Result.failure(IllegalStateException("No se pudo registrar el usuario"))
    }

    override suspend fun verificarCredenciales(
        correo: String,
        password: String
    ): Result<SesionAuth> = try {
        if (almacenamiento.verificarCredenciales(correo, password)) {
            val nombre = almacenamiento.obtenerNombreUsuario(correo) ?: correo.substringBefore("@")
            almacenamiento.guardarSesion(nombre, correo)
            Result.success(SesionAuth(nombre = nombre, correo = correo))
        } else {
            Result.failure(IllegalStateException(
                "El correo o la contraseña no coinciden con ninguna cuenta"
            ))
        }
    } catch (e: Exception) {
        Result.failure(IllegalStateException(
            "El correo o la contraseña no coinciden con ninguna cuenta"
        ))
    }
}
