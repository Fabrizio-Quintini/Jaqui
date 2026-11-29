package com.example.jaqui.repository

import com.example.jaqui.data.remote.GoogleTranslateApiService
import com.example.jaqui.data.remote.MyMemoryApiService
import com.example.jaqui.data.remote.dto.TraduccionResponse
import com.example.jaqui.model.VocabularioTransporte

interface TraduccionRepository {
    suspend fun obtenerTraduccion(turco: String): Result<TraduccionResponse>
}

/**
 * Traduce turco → español usando solo APIs externas: primero Google Translate,
 * luego MyMemory. Si no hay red, devuelve la copia incluida en la app.
 */
class TraduccionRepositoryImpl(
    private val google: GoogleTranslateApiService,
    private val myMemory: MyMemoryApiService
) : TraduccionRepository {

    override suspend fun obtenerTraduccion(turco: String): Result<TraduccionResponse> {
        traducirConGoogle(turco)?.let { return Result.success(it) }
        traducirConMyMemory(turco)?.let { return Result.success(it) }
        return Result.success(traduccionLocal(turco))
    }

    private suspend fun traducirConGoogle(turco: String): TraduccionResponse? = try {
        val respuesta = google.traducir(texto = turco)
        val cuerpo = respuesta.body() ?: return null
        val texto = cuerpo.asJsonArray
            .get(0).asJsonArray
            .get(0).asJsonArray
            .get(0).asString
            .takeIf { it.isNotBlank() } ?: return null

        TraduccionResponse(
            turco = turco,
            espanol = texto,
            imagen = imagenDe(turco),
            fuente = "api-externa",
            proveedor = "google-translate"
        )
    } catch (e: Exception) {
        null
    }

    private suspend fun traducirConMyMemory(turco: String): TraduccionResponse? = try {
        val respuesta = myMemory.traducir(texto = turco)
        val texto = respuesta.body()?.responseData?.translatedText
            ?.takeIf { it.isNotBlank() } ?: return null

        TraduccionResponse(
            turco = turco,
            espanol = texto,
            imagen = imagenDe(turco),
            fuente = "api-externa",
            proveedor = "mymemory"
        )
    } catch (e: Exception) {
        null
    }

    private fun traduccionLocal(turco: String): TraduccionResponse {
        val palabra = VocabularioTransporte.buscar(turco)
        return TraduccionResponse(
            turco = turco,
            espanol = palabra?.espanol ?: "Sin traducción guardada",
            imagen = palabra?.imagen ?: "📖",
            fuente = "copia-local",
            proveedor = null,
            aviso = "Sin conexión: se usa el vocabulario incluido"
        )
    }

    private fun imagenDe(turco: String): String =
        VocabularioTransporte.buscar(turco)?.imagen ?: "📖"
}
