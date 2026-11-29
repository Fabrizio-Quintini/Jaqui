package com.example.jaqui

import com.example.jaqui.data.local.JaquiDataStore
import com.example.jaqui.data.remote.dto.TraduccionResponse
import com.example.jaqui.model.Palabra
import com.example.jaqui.repository.ContenidoRepositoryImpl
import com.example.jaqui.repository.TraduccionRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

class ContenidoRepositoryTest {

    private val almacenamiento = mockk<JaquiDataStore>(relaxed = true)
    private val traduccion = mockk<TraduccionRepository>(relaxed = true)
    private val repositorio = ContenidoRepositoryImpl(almacenamiento, traduccion)

    @Test
    fun `obtener palabras del catalogo incluido y guardar cache`() = runTest {
        coEvery { almacenamiento.guardarPalabras(any()) } returns Unit

        val resultado = repositorio.obtenerPalabras().getOrThrow()

        assertEquals(16, resultado.palabras.size)
        assertEquals("Auto", resultado.palabras[0].espanol)
        assertEquals("vocabulario incluido", resultado.origen)
        assertTrue(resultado.palabras.any { it.turco == "Taksi" && it.espanol == "Taxi" })
        coVerify { almacenamiento.guardarPalabras(any()) }
    }

    @Test
    fun `si falla la escritura usa el cache de DataStore`() = runTest {
        coEvery { almacenamiento.guardarPalabras(any()) } throws IOException("sin almacenamiento")
        coEvery { almacenamiento.obtenerPalabrasCache() } returns listOf(
            Palabra("🚗", "Araba", "Auto")
        )

        val resultado = repositorio.obtenerPalabras().getOrThrow()

        assertEquals("caché DataStore (sin conexión)", resultado.origen)
        assertEquals("Araba", resultado.palabras[0].turco)
    }

    @Test
    fun `traduccion expone proveedor de la API externa`() = runTest {
        coEvery { traduccion.obtenerTraduccion("Kitap") } returns Result.success(
            TraduccionResponse("Kitap", "Libro", "📚", "api-externa", "google-translate")
        )

        val resultado = repositorio.obtenerTraduccion("Kitap").getOrThrow()

        assertEquals("Libro", resultado.espanol)
        assertEquals("google-translate", resultado.proveedor)
    }

    @Test
    fun `traduccion sin conexion usa la copia incluida`() = runTest {
        coEvery { traduccion.obtenerTraduccion("Kitap") } returns Result.success(
            TraduccionResponse("Kitap", "Libro", "📚", "copia-local", null, "Sin conexión")
        )

        val resultado = repositorio.obtenerTraduccion("Kitap").getOrThrow()

        assertEquals("copia-local", resultado.fuente)
        assertEquals("Libro", resultado.espanol)
    }
}
