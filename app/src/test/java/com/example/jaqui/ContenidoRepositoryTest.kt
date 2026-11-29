package com.example.jaqui

import com.example.jaqui.data.local.JaquiDataStore
import com.example.jaqui.data.remote.ContenidoApiService
import com.example.jaqui.data.remote.dto.PalabraRemote
import com.example.jaqui.data.remote.dto.TraduccionResponse
import com.example.jaqui.model.Palabra
import com.example.jaqui.repository.ContenidoRepositoryImpl
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import retrofit2.Response
import java.io.IOException

class ContenidoRepositoryTest {

    private val api = mockk<ContenidoApiService>()
    private val almacenamiento = mockk<JaquiDataStore>(relaxed = true)
    private val repositorio = ContenidoRepositoryImpl(api, almacenamiento)

    @Test
    fun `obtener palabras del microservicio y guardar cache`() = runTest {
        coEvery { api.getPalabras() } returns Response.success(
            listOf(PalabraRemote("Araba", "Auto", "🚗"))
        )

        val resultado = repositorio.obtenerPalabras().getOrThrow()

        assertEquals(1, resultado.palabras.size)
        assertEquals("Auto", resultado.palabras[0].espanol)
        assertEquals("microservicio contenido-service", resultado.origen)
        coVerify { almacenamiento.guardarPalabras(any()) }
    }

    @Test
    fun `sin conexion usa el cache local`() = runTest {
        coEvery { api.getPalabras() } throws IOException("sin red")
        coEvery { almacenamiento.obtenerPalabrasCache() } returns listOf(
            Palabra("🚗", "Araba", "Auto")
        )

        val resultado = repositorio.obtenerPalabras().getOrThrow()

        assertEquals("caché DataStore (sin conexión)", resultado.origen)
        assertEquals("Araba", resultado.palabras[0].turco)
    }

    @Test
    fun `traduccion del microservicio expone proveedor de la API externa`() = runTest {
        coEvery { api.getTraduccion("Kitap") } returns Response.success(
            TraduccionResponse("Kitap", "Libro", "📚", "api-externa", "google-translate")
        )

        val resultado = repositorio.obtenerTraduccion("Kitap").getOrThrow()

        assertEquals("Libro", resultado.espanol)
        assertEquals("google-translate", resultado.proveedor)
    }

    @Test
    fun `traduccion sin conexion devuelve error`() = runTest {
        coEvery { api.getTraduccion("Kitap") } throws IOException("sin red")

        val resultado = repositorio.obtenerTraduccion("Kitap")

        assertTrue(resultado.isFailure)
        assertTrue(resultado.exceptionOrNull() is IOException)
    }
}
