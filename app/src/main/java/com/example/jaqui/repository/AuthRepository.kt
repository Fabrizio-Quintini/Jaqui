package com.example.jaqui.repository

import com.example.jaqui.data.local.JaquiDataStore

interface AuthRepository {
    suspend fun registrar(nombre: String, correo: String, password: String): Result<String>
    suspend fun verificarCredenciales(correo: String, password: String): Result<String>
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
    ): Result<String> = try {
        if (almacenamiento.usuarioExiste(correo)) {
            Result.failure(IllegalStateException("El correo ya está registrado. Inicia sesión."))
        } else {
            almacenamiento.guardarUsuario(nombre, correo, password)
            Result.success("almacenamiento local")
        }
    } catch (e: Exception) {
        Result.failure(IllegalStateException("No se pudo registrar el usuario"))
    }

    override suspend fun verificarCredenciales(
        correo: String,
        password: String
    ): Result<String> = try {
        if (almacenamiento.verificarCredenciales(correo, password)) {
            Result.success("almacenamiento local")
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
