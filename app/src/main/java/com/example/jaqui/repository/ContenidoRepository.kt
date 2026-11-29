package com.example.jaqui.repository

import com.example.jaqui.data.local.JaquiDataStore
import com.example.jaqui.data.remote.ContenidoApiService
import com.example.jaqui.data.remote.dto.TraduccionResponse
import com.example.jaqui.model.Palabra
import com.example.jaqui.model.VocabularioTransporte

data class PalabrasResultado(
    val palabras: List<Palabra>,
    val origen: String
)

interface ContenidoRepository {
    suspend fun obtenerPalabras(): Result<PalabrasResultado>
    suspend fun obtenerTraduccion(turco: String): Result<TraduccionResponse>
}

class ContenidoRepositoryImpl(
    private val api: ContenidoApiService,
    private val almacenamiento: JaquiDataStore
) : ContenidoRepository {

    override suspend fun obtenerPalabras(): Result<PalabrasResultado> = try {
        val respuesta = api.getPalabras()
        val cuerpo = respuesta.body()

        if (respuesta.isSuccessful && !cuerpo.isNullOrEmpty()) {
            val palabras = cuerpo.map { Palabra(it.imagen, it.turco, it.espanol) }
            almacenamiento.guardarPalabras(palabras)
            Result.success(PalabrasResultado(palabras, "microservicio contenido-service"))
        } else {
            Result.success(fallbackLocal())
        }
    } catch (e: Exception) {
        Result.success(fallbackLocal())
    }

    override suspend fun obtenerTraduccion(turco: String): Result<TraduccionResponse> = try {
        val respuesta = api.getTraduccion(turco)
        val cuerpo = respuesta.body()

        if (respuesta.isSuccessful && cuerpo != null) {
            Result.success(cuerpo)
        } else {
            Result.failure(IllegalStateException("No se pudo traducir \"$turco\""))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    private suspend fun fallbackLocal(): PalabrasResultado {
        val cache = almacenamiento.obtenerPalabrasCache()
        return if (cache.isNotEmpty()) {
            PalabrasResultado(cache, "caché DataStore (sin conexión)")
        } else {
            PalabrasResultado(
                VocabularioTransporte.palabras,
                "vocabulario local (sin conexión)"
            )
        }
    }
}
