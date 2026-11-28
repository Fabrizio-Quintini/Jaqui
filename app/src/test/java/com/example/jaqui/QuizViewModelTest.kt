package com.example.jaqui

import com.example.jaqui.model.VocabularioMemoria
import com.example.jaqui.model.VocabularioTransporte
import com.example.jaqui.viewmodel.QuizViewModel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class QuizViewModelTest {

    private val traducciones = (
        VocabularioTransporte.palabras.map { it.turco to it.espanol } +
            VocabularioMemoria.pares.map { it.turco to it.espanol }
        ).toMap()

    @Test
    fun `responder correctamente suma un punto`() {
        val viewModel = QuizViewModel()
        val correcta = traducciones[viewModel.obtenerPalabraTurca()]!!

        viewModel.responder(correcta)

        assertEquals(1, viewModel.estado.value.puntuacion)
        assertEquals("¡Correcto!", viewModel.estado.value.mensaje)
    }

    @Test
    fun `responder incorrectamente no suma puntos`() {
        val viewModel = QuizViewModel()
        val correcta = traducciones[viewModel.obtenerPalabraTurca()]!!
        val incorrecta = viewModel.estado.value.opciones.first { it != correcta }

        viewModel.responder(incorrecta)

        assertEquals(0, viewModel.estado.value.puntuacion)
        assertTrue(viewModel.estado.value.mensaje!!.contains(correcta))
    }

    @Test
    fun `ignora una segunda respuesta en la misma pregunta`() {
        val viewModel = QuizViewModel()
        val correcta = traducciones[viewModel.obtenerPalabraTurca()]!!
        val incorrecta = viewModel.estado.value.opciones.first { it != correcta }

        viewModel.responder(correcta)
        viewModel.responder(incorrecta)

        assertEquals(1, viewModel.estado.value.puntuacion)
        assertEquals(correcta, viewModel.estado.value.respuestaSeleccionada)
    }

    @Test
    fun `no avanza sin haber respondido`() {
        val viewModel = QuizViewModel()

        viewModel.siguientePregunta()

        assertEquals(0, viewModel.estado.value.preguntasRespondidas)
        assertNull(viewModel.estado.value.respuestaSeleccionada)
    }

    @Test
    fun `reiniciar limpia puntuacion y estado`() {
        val viewModel = QuizViewModel()
        viewModel.responder(traducciones[viewModel.obtenerPalabraTurca()]!!)

        viewModel.reiniciar()

        assertEquals(0, viewModel.estado.value.puntuacion)
        assertEquals(0, viewModel.estado.value.preguntasRespondidas)
        assertNull(viewModel.estado.value.respuestaSeleccionada)
    }

    @Test
    fun `termina despues de responder todas las preguntas`() {
        val viewModel = QuizViewModel()

        repeat(viewModel.obtenerTotalPreguntas()) {
            viewModel.responder(traducciones[viewModel.obtenerPalabraTurca()]!!)
            viewModel.siguientePregunta()
        }

        assertTrue(viewModel.estado.value.terminado)
        assertEquals(viewModel.obtenerTotalPreguntas(), viewModel.estado.value.puntuacion)
    }
}
