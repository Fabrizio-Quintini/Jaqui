package com.example.jaqui

import com.example.jaqui.data.local.JaquiDataStore
import com.example.jaqui.data.remote.AuthApiService
import com.example.jaqui.data.remote.dto.CuentaResponse
import com.example.jaqui.repository.AuthRepositoryImpl
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import retrofit2.Response
import java.io.IOException

class AuthRepositoryTest {

    private val api = mockk<AuthApiService>()
    private val almacenamiento = mockk<JaquiDataStore>(relaxed = true)
    private val repositorio = AuthRepositoryImpl(api, almacenamiento)

    @Test
    fun `registro remoto exitoso replica usuario en DataStore`() = runTest {
        coEvery { api.register(any()) } returns Response.success(
            CuentaResponse("ana@correo.com", "Ana", "Usuario registrado")
        )

        val resultado = repositorio.registrar("Ana", "ana@correo.com", "12345678").getOrThrow()

        assertEquals("microservicio auth-service", resultado)
        coVerify { almacenamiento.guardarUsuario("Ana", "ana@correo.com", "12345678") }
    }

    @Test
    fun `correo duplicado devuelve error`() = runTest {
        val respuesta = mockk<Response<CuentaResponse>>(relaxed = true)
        coEvery { respuesta.isSuccessful } returns false
        coEvery { respuesta.code() } returns 409
        coEvery { api.register(any()) } returns respuesta

        val resultado = repositorio.registrar("Ana", "ana@correo.com", "12345678")

        assertTrue(resultado.isFailure)
        assertTrue(resultado.exceptionOrNull()!!.message!!.contains("ya está registrado"))
    }

    @Test
    fun `credenciales invalidas devuelven error`() = runTest {
        val respuesta = mockk<Response<CuentaResponse>>(relaxed = true)
        coEvery { respuesta.isSuccessful } returns false
        coEvery { respuesta.code() } returns 401
        coEvery { api.login(any()) } returns respuesta

        val resultado = repositorio.verificarCredenciales("ana@correo.com", "mal Password")

        assertTrue(resultado.isFailure)
    }

    @Test
    fun `sin microservicio hace fallback a almacenamiento local`() = runTest {
        coEvery { api.login(any()) } throws IOException("sin red")
        coEvery { almacenamiento.verificarCredenciales(any(), any()) } returns true

        val resultado = repositorio.verificarCredenciales("ana@correo.com", "12345678").getOrThrow()

        assertEquals("almacenamiento local (fallback)", resultado)
    }
}
