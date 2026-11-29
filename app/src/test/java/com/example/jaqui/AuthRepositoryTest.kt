package com.example.jaqui

import com.example.jaqui.data.local.JaquiDataStore
import com.example.jaqui.repository.AuthRepositoryImpl
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AuthRepositoryTest {

    private val almacenamiento = mockk<JaquiDataStore>(relaxed = true)
    private val repositorio = AuthRepositoryImpl(almacenamiento)

    @Test
    fun `registro local guarda el usuario en DataStore`() = runTest {
        coEvery { almacenamiento.usuarioExiste("ana@correo.com") } returns false
        coEvery { almacenamiento.guardarUsuario(any(), any(), any()) } returns Unit

        val resultado = repositorio.registrar("Ana", "ana@correo.com", "12345678").getOrThrow()

        assertEquals("Ana", resultado.nombre)
        assertEquals("ana@correo.com", resultado.correo)
        coVerify { almacenamiento.guardarUsuario("Ana", "ana@correo.com", "12345678") }
        coVerify { almacenamiento.guardarSesion("Ana", "ana@correo.com") }
    }

    @Test
    fun `correo duplicado devuelve error`() = runTest {
        coEvery { almacenamiento.usuarioExiste("ana@correo.com") } returns true

        val resultado = repositorio.registrar("Ana", "ana@correo.com", "12345678")

        assertTrue(resultado.isFailure)
        assertTrue(resultado.exceptionOrNull()!!.message!!.contains("ya está registrado"))
    }

    @Test
    fun `credenciales invalidas devuelven error`() = runTest {
        coEvery { almacenamiento.verificarCredenciales("ana@correo.com", "mal Password") } returns false

        val resultado = repositorio.verificarCredenciales("ana@correo.com", "mal Password")

        assertTrue(resultado.isFailure)
    }

    @Test
    fun `login local correcto devuelve exito`() = runTest {
        coEvery { almacenamiento.verificarCredenciales("ana@correo.com", "12345678") } returns true
        coEvery { almacenamiento.obtenerNombreUsuario("ana@correo.com") } returns "Ana"

        val resultado = repositorio.verificarCredenciales("ana@correo.com", "12345678").getOrThrow()

        assertEquals("Ana", resultado.nombre)
        assertEquals("ana@correo.com", resultado.correo)
        coVerify { almacenamiento.guardarSesion("Ana", "ana@correo.com") }
    }
}
