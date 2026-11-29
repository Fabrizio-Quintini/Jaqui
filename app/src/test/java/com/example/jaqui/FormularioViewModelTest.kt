
package com.example.jaqui

import android.app.Application
import com.example.jaqui.viewmodel.FormularioViewModel
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class FormularioViewModelTest {

    private lateinit var viewModel: FormularioViewModel

    @BeforeEach
    fun preparar() {
        val application = mockk<Application>(relaxed = true)
        viewModel = FormularioViewModel(application)
    }

    @Test
    fun `debe actualizar el nombre`() {
        viewModel.onNombreChange("Fabrizio")
        assertEquals("Fabrizio", viewModel.estado.value.nombre)
    }

    @Test
    fun `debe actualizar el correo`() {
        viewModel.onCorreoChange("prueba@gmail.com")
        assertEquals("prueba@gmail.com", viewModel.estado.value.correo)
    }

    @Test
    fun `debe actualizar la contraseña`() {
        viewModel.onPasswordChange("12345678")
        assertEquals("12345678", viewModel.estado.value.password)
    }

    @Test
    fun `debe actualizar la confirmacion de contraseña`() {
        viewModel.onConfirmarPasswordChange("12345678")
        assertEquals("12345678", viewModel.estado.value.confirmarPassword)
    }

    @Test
    fun `debe aceptar los terminos`() {
        viewModel.onAceptaTerminosChange(true)
        assertTrue(viewModel.estado.value.aceptaTerminos)
    }

    @Test
    fun `no debe aceptar los terminos inicialmente`() {
        assertFalse(viewModel.estado.value.aceptaTerminos)
    }

    @Test
    fun `debe mostrar error cuando el nombre esta vacio`() {
        viewModel.registrar {}

        assertEquals(
            "El nombre es obligatorio",
            viewModel.estado.value.errores.nombre
        )
    }

    @Test
    fun `debe mostrar error cuando el correo es invalido`() {
        completarFormulario()
        viewModel.onCorreoChange("correo-invalido")

        viewModel.registrar {}

        assertEquals(
            "Correo inválido",
            viewModel.estado.value.errores.correo
        )
    }

    @Test
    fun `debe mostrar error cuando la contraseña es corta`() {
        completarFormulario()
        viewModel.onPasswordChange("123")
        viewModel.onConfirmarPasswordChange("123")

        viewModel.registrar {}

        assertEquals(
            "Debe tener al menos 8 caracteres",
            viewModel.estado.value.errores.password
        )
    }

    @Test
    fun `debe mostrar error cuando las contraseñas no coinciden`() {
        completarFormulario()
        viewModel.onPasswordChange("12345678")
        viewModel.onConfirmarPasswordChange("87654321")

        viewModel.registrar {}

        assertEquals(
            "Las contraseñas no coinciden",
            viewModel.estado.value.errores.confirmarPassword
        )
    }

    @Test
    fun `debe mostrar error cuando no acepta los terminos`() {
        completarFormulario()
        viewModel.onAceptaTerminosChange(false)

        viewModel.registrar {}

        assertEquals(
            "Debes aceptar los términos y condiciones",
            viewModel.estado.value.errores.aceptaTerminos
        )
    }

    private fun completarFormulario() {
        viewModel.onNombreChange("Fabrizio")
        viewModel.onCorreoChange("prueba@gmail.com")
        viewModel.onPasswordChange("12345678")
        viewModel.onConfirmarPasswordChange("12345678")
        viewModel.onAceptaTerminosChange(true)
    }
}
