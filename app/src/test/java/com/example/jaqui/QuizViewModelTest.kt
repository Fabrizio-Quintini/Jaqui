package com.example.jaqui

import android.app.Application
import com.example.jaqui.data.local.JaquiDataStore
import com.example.jaqui.model.VocabularioMemoria
import com.example.jaqui.model.VocabularioTransporte
import com.example.jaqui.viewmodel.QuizViewModel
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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuizViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var app: Application
    private lateinit var almacenamiento: JaquiDataStore

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(dispatcher)
        app = mockk(relaxed = true)
        almacenamiento = mockk(relaxed = true)
        coEvery { almacenamiento.sesion } returns flowOf(null)
        coEvery { almacenamiento.obtenerEstadoQuiz() } returns null
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun crear() = QuizViewModel(app, almacenamiento)

    private val traducciones = (
        VocabularioTransporte.palabras.map { it.turco to it.espanol } +
            VocabularioMemoria.pares.map { it.turco to it.espanol }
        ).toMap()

    @Test
    fun `responder correctamente suma un punto`() = runTest(dispatcher) {
        val viewModel = crear(); advanceUntilIdle()
        val correcta = traducciones[viewModel.obtenerPalabraTurca()]!!

        viewModel.responder(correcta); advanceUntilIdle()

        assertEquals(1, viewModel.estado.value.puntuacion)
        assertEquals("¡Correcto!", viewModel.estado.value.mensaje)
    }

    @Test
    fun `responder incorrectamente no suma puntos`() = runTest(dispatcher) {
        val viewModel = crear(); advanceUntilIdle()
        val correcta = traducciones[viewModel.obtenerPalabraTurca()]!!
        val incorrecta = viewModel.estado.value.opciones.first { it != correcta }

        viewModel.responder(incorrecta); advanceUntilIdle()

        assertEquals(0, viewModel.estado.value.puntuacion)
        assertTrue(viewModel.estado.value.mensaje!!.contains(correcta))
    }

    @Test
    fun `ignora una segunda respuesta en la misma pregunta`() = runTest(dispatcher) {
        val viewModel = crear(); advanceUntilIdle()
        val correcta = traducciones[viewModel.obtenerPalabraTurca()]!!
        val incorrecta = viewModel.estado.value.opciones.first { it != correcta }

        viewModel.responder(correcta); advanceUntilIdle()
        viewModel.responder(incorrecta); advanceUntilIdle()

        assertEquals(1, viewModel.estado.value.puntuacion)
        assertEquals(correcta, viewModel.estado.value.respuestaSeleccionada)
    }

    @Test
    fun `no avanza sin haber respondido`() = runTest(dispatcher) {
        val viewModel = crear(); advanceUntilIdle()

        viewModel.siguientePregunta(); advanceUntilIdle()

        assertEquals(0, viewModel.estado.value.preguntasRespondidas)
        assertNull(viewModel.estado.value.respuestaSeleccionada)
    }

    @Test
    fun `reiniciar limpia puntuacion y estado`() = runTest(dispatcher) {
        val viewModel = crear(); advanceUntilIdle()
        viewModel.responder(traducciones[viewModel.obtenerPalabraTurca()]!!); advanceUntilIdle()

        viewModel.reiniciar(); advanceUntilIdle()

        assertEquals(0, viewModel.estado.value.puntuacion)
        assertEquals(0, viewModel.estado.value.preguntasRespondidas)
        assertNull(viewModel.estado.value.respuestaSeleccionada)
    }

    @Test
    fun `termina despues de responder todas las preguntas`() = runTest(dispatcher) {
        val viewModel = crear(); advanceUntilIdle()

        repeat(viewModel.obtenerTotalPreguntas()) {
            viewModel.responder(traducciones[viewModel.obtenerPalabraTurca()]!!)
            advanceUntilIdle()
            viewModel.siguientePregunta()
            advanceUntilIdle()
        }

        assertTrue(viewModel.estado.value.terminado)
        assertEquals(viewModel.obtenerTotalPreguntas(), viewModel.estado.value.puntuacion)
    }
}
