
package com.example.jaqui

import android.app.Application
import com.example.jaqui.viewmodel.LoginViewModel
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class LoginViewModelTest {

    private lateinit var viewModel: LoginViewModel

    @BeforeEach
    fun preparar() {
        val application = mockk<Application>(relaxed = true)
        viewModel = LoginViewModel(application)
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
    fun `debe mostrar error cuando el correo esta vacio`() {
        viewModel.iniciarSesion {}

        assertEquals(
            "El correo es obligatorio",
            viewModel.estado.value.errores.correo
        )
    }

    @Test
    fun `debe mostrar error cuando el correo es invalido`() {
        viewModel.onCorreoChange("correo-invalido")
        viewModel.onPasswordChange("12345678")

        viewModel.iniciarSesion {}

        assertEquals(
            "Correo inválido",
            viewModel.estado.value.errores.correo
        )
    }

    @Test
    fun `debe mostrar error cuando la contraseña esta vacia`() {
        viewModel.onCorreoChange("prueba@gmail.com")

        viewModel.iniciarSesion {}

        assertEquals(
            "La contraseña es obligatoria",
            viewModel.estado.value.errores.password
        )
    }

    @Test
    fun `debe limpiar errores al modificar el correo`() {
        viewModel.onCorreoChange("correo-invalido")
        viewModel.iniciarSesion {}

        viewModel.onCorreoChange("prueba@gmail.com")

        assertEquals(null, viewModel.estado.value.errores.correo)
        assertEquals(null, viewModel.estado.value.errores.general)
    }

    @Test
    fun `debe limpiar errores al modificar la contraseña`() {
        viewModel.onCorreoChange("prueba@gmail.com")
        viewModel.iniciarSesion {}

        viewModel.onPasswordChange("12345678")

        assertEquals(null, viewModel.estado.value.errores.password)
        assertEquals(null, viewModel.estado.value.errores.general)
    }
}
