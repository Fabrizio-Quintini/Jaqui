package com.example.jaqui

import com.example.jaqui.viewmodel.PronunciacionViewModel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PronunciacionViewModelTest {

    @Test
    fun `reconocimiento exacto suma puntaje`() {
        val viewModel = PronunciacionViewModel()
        val objetivo = viewModel.estado.value.palabras[0].turco

        viewModel.onResultadoReconocido(objetivo)

        assertEquals(1, viewModel.estado.value.puntaje)
        assertEquals(1, viewModel.estado.value.respondidas)
        assertTrue(viewModel.estado.value.mensaje!!.contains("Correcto", ignoreCase = true))
    }

    @Test
    fun `reconocimiento incorrecto no suma puntaje`() {
        val viewModel = PronunciacionViewModel()

        viewModel.onResultadoReconocido("palabra inexistente xyz")

        assertEquals(0, viewModel.estado.value.puntaje)
        assertEquals(1, viewModel.estado.value.respondidas)
        assertFalse(viewModel.estado.value.mensaje!!.contains("Correcto", ignoreCase = true))
    }

    @Test
    fun `normalizar ignora mayusculas y espacios`() {
        val viewModel = PronunciacionViewModel()
        val normalizado = viewModel.normalizar("  Araba  ")
        assertEquals("araba", normalizado)
    }

    @Test
    fun `siguiente avanza y reiniciar limpia`() {
        val viewModel = PronunciacionViewModel()
        val objetivo = viewModel.estado.value.palabras[0].turco
        viewModel.onResultadoReconocido(objetivo)
        viewModel.siguiente()

        assertEquals(1, viewModel.estado.value.indiceActual)
        assertEquals("", viewModel.estado.value.textoReconocido)

        viewModel.reiniciar()
        assertEquals(0, viewModel.estado.value.indiceActual)
        assertEquals(0, viewModel.estado.value.puntaje)
        assertEquals(0, viewModel.estado.value.respondidas)
    }
}