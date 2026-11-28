package com.example.jaqui.repository

import com.example.jaqui.data.local.JaquiDataStore
import com.example.jaqui.data.remote.AuthApiService
import com.example.jaqui.data.remote.dto.LoginRequest
import com.example.jaqui.data.remote.dto.RegisterRequest

interface AuthRepository {
    suspend fun registrar(nombre: String, correo: String, password: String): Result<String>
    suspend fun verificarCredenciales(correo: String, password: String): Result<String>
}

class AuthRepositoryImpl(
    private val api: AuthApiService,
    private val almacenamiento: JaquiDataStore
) : AuthRepository {

    override suspend fun registrar(
        nombre: String,
        correo: String,
        password: String
    ): Result<String> = try {
        val respuesta = api.register(RegisterRequest(nombre, correo, password))

        when {
            respuesta.isSuccessful -> {
                almacenamiento.guardarUsuario(nombre, correo, password)
                Result.success("microservicio auth-service")
            }

            respuesta.code() == 409 -> {
                Result.failure(IllegalStateException("El correo ya está registrado. Inicia sesión."))
            }

            else -> {
                // Si el servicio falla, se mantiene la funcionalidad local de la Experiencia 2.
                almacenamiento.guardarUsuario(nombre, correo, password)
                Result.success("almacenamiento local (fallback)")
            }
        }
    } catch (e: Exception) {
        almacenamiento.guardarUsuario(nombre, correo, password)
        Result.success("almacenamiento local (fallback)")
    }

    override suspend fun verificarCredenciales(
        correo: String,
        password: String
    ): Result<String> = try {
        val respuesta = api.login(LoginRequest(correo, password))

        when {
            respuesta.isSuccessful -> {
                val nombre = respuesta.body()?.nombre?.takeIf { it.isNotBlank() } ?: correo
                almacenamiento.guardarUsuario(nombre, correo, password)
                Result.success("microservicio auth-service")
            }

            respuesta.code() == 401 -> {
                Result.failure(IllegalStateException(
                    "El correo o la contraseña no coinciden con ninguna cuenta"
                ))
            }

            else -> verificarLocal(correo, password)
        }
    } catch (e: Exception) {
        verificarLocal(correo, password)
    }

    private suspend fun verificarLocal(correo: String, password: String): Result<String> {
        return if (almacenamiento.verificarCredenciales(correo, password)) {
            Result.success("almacenamiento local (fallback)")
        } else {
            Result.failure(IllegalStateException(
                "El correo o la contraseña no coinciden con ninguna cuenta"
            ))
        }
    }
}
