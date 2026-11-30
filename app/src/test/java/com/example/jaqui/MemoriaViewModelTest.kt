package com.example.jaqui

import android.app.Application
import com.example.jaqui.viewmodel.MemoriaViewModel
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MemoriaViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var app: Application

    @BeforeEach
    fun configurarDispatcher() {
        Dispatchers.setMain(dispatcher)
        app = mockk(relaxed = true)
    }

    @AfterEach
    fun restaurarDispatcher() {
        Dispatchers.resetMain()
    }

    private fun crear(): MemoriaViewModel = MemoriaViewModel(app, mockk(relaxed = true) {
        coEvery { sesion } returns flowOf(null)
        coEvery { obtenerEstadoMemoria() } returns null
    })

    @Test
    fun `reiniciar crea veinte cartas y diez pares`() = runTest(dispatcher) {
        val viewModel = crear(); advanceUntilIdle()

        assertEquals(20, viewModel.estado.value.cartas.size)
        assertEquals(10, viewModel.estado.value.totalPares)
        assertEquals(10, viewModel.estado.value.cartas.distinctBy { it.parId }.size)
    }

    @Test
    fun `emparejar dos cartas del mismo par suma acierto`() = runTest(dispatcher) {
        val viewModel = crear(); advanceUntilIdle()
        val par = viewModel.estado.value.cartas.filter { it.parId == 0 }

        viewModel.onCartaClick(par[0].id)
        viewModel.onCartaClick(par[1].id)
        advanceUntilIdle()

        assertEquals(1, viewModel.estado.value.aciertos)
        assertTrue(viewModel.estado.value.cartas.first { it.id == par[0].id }.emparejada)
        assertTrue(viewModel.estado.value.cartas.first { it.id == par[1].id }.emparejada)
    }

    @Test
    fun `fallar bloquea y luego oculta las cartas`() = runTest(dispatcher) {
        val viewModel = crear(); advanceUntilIdle()
        val cartas = viewModel.estado.value.cartas
        val primera = cartas.first { it.parId == 0 }
        val segunda = cartas.first { it.parId == 1 }

        viewModel.onCartaClick(primera.id)
        viewModel.onCartaClick(segunda.id)

        assertTrue(viewModel.estado.value.bloqueado)
        advanceUntilIdle()
        assertFalse(viewModel.estado.value.bloqueado)
        assertFalse(viewModel.estado.value.cartas.first { it.id == primera.id }.revelada)
        assertFalse(viewModel.estado.value.cartas.first { it.id == segunda.id }.revelada)
    }

    @Test
    fun `completar todos los pares termina el juego`() = runTest(dispatcher) {
        val viewModel = crear(); advanceUntilIdle()

        repeat(viewModel.estado.value.totalPares) { parId ->
            val par = viewModel.estado.value.cartas.filter { it.parId == parId }
            viewModel.onCartaClick(par[0].id)
            viewModel.onCartaClick(par[1].id)
            advanceUntilIdle()
        }

        assertTrue(viewModel.estado.value.terminado)
        assertEquals(10, viewModel.estado.value.aciertos)
        assertTrue(viewModel.estado.value.mensaje!!.contains("Ganaste"))
    }
}
