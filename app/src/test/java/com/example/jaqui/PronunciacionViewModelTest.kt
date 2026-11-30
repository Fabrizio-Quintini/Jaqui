package com.example.jaqui

import android.app.Application
import com.example.jaqui.viewmodel.PronunciacionViewModel
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class PronunciacionViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var app: Application

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(dispatcher)
        app = mockk(relaxed = true)
    }

    @AfterEach
    fun tearDown() { Dispatchers.resetMain() }

    private fun crear(): PronunciacionViewModel = PronunciacionViewModel(app, mockk(relaxed = true) {
        coEvery { sesion } returns kotlinx.coroutines.flow.flowOf(null)
        coEvery { obtenerEstadoPronunciacion() } returns null
    })

    @Test
    fun `reconocimiento exacto suma puntaje`() = runTest(dispatcher) {
        val viewModel = crear(); advanceUntilIdle()
        val objetivo = viewModel.estado.value.palabras[0].turco

        viewModel.onResultadoReconocido(objetivo); advanceUntilIdle()

        assertEquals(1, viewModel.estado.value.puntaje)
        assertEquals(1, viewModel.estado.value.respondidas)
        assertTrue(viewModel.estado.value.mensaje!!.contains("Correcto", ignoreCase = true))
    }

    @Test
    fun `reconocimiento incorrecto no suma puntaje`() = runTest(dispatcher) {
        val viewModel = crear(); advanceUntilIdle()

        viewModel.onResultadoReconocido("palabra inexistente xyz"); advanceUntilIdle()

        assertEquals(0, viewModel.estado.value.puntaje)
        assertEquals(1, viewModel.estado.value.respondidas)
        assertFalse(viewModel.estado.value.mensaje!!.contains("Correcto", ignoreCase = true))
    }

    @Test
    fun `normalizar ignora mayusculas y espacios`() = runTest(dispatcher) {
        val viewModel = crear(); advanceUntilIdle()
        val normalizado = viewModel.normalizar("  Araba  ")
        assertEquals("araba", normalizado)
    }

    @Test
    fun `siguiente avanza y reiniciar limpia`() = runTest(dispatcher) {
        val viewModel = crear(); advanceUntilIdle()
        val objetivo = viewModel.estado.value.palabras[0].turco
        viewModel.onResultadoReconocido(objetivo); advanceUntilIdle()
        viewModel.siguiente(); advanceUntilIdle()

        assertEquals(1, viewModel.estado.value.indiceActual)
        assertEquals("", viewModel.estado.value.textoReconocido)

        viewModel.reiniciar(); advanceUntilIdle()
        assertEquals(0, viewModel.estado.value.indiceActual)
        assertEquals(0, viewModel.estado.value.puntaje)
        assertEquals(0, viewModel.estado.value.respondidas)
    }
}