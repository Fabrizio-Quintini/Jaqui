package com.example.jaqui.repository

import com.example.jaqui.data.local.JaquiDataStore
import com.example.jaqui.data.remote.AuthApiService
import com.example.jaqui.data.remote.ContenidoApiService
import com.example.jaqui.data.remote.dto.TraduccionResponse
import com.example.jaqui.model.Palabra
import com.example.jaqui.model.VocabularioTransporte

data class PalabrasResultado(
    val palabras: List<Palabra>,
    val origen: String
)

data class EstadoServicios(
    val autorizacion: String,
    val contenidos: String,
    val traduccion: TraduccionResponse?
)

interface ContenidoRepository {
    suspend fun obtenerPalabras(): Result<PalabrasResultado>
    suspend fun obtenerTraduccion(turco: String): Result<TraduccionResponse>
    suspend fun estadoServicios(): Result<EstadoServicios>
}

class ContenidoRepositoryImpl(
    private val api: ContenidoApiService,
    private val authApi: AuthApiService,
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

    override suspend fun estadoServicios(): Result<EstadoServicios> = try {
        val auth = authApi.health()
        val contenido = api.health()
        val traduccion = api.getTraduccion("Kitap")

        Result.success(
            EstadoServicios(
                autorizacion = if (auth.isSuccessful) "ok" else "error ${auth.code()}",
                contenidos = if (contenido.isSuccessful) "ok" else "error ${contenido.code()}",
                traduccion = traduccion.body()
            )
        )
    } catch (e: Exception) {
        Result.success(
            EstadoServicios(
                autorizacion = "sin conexión",
                contenidos = "sin conexión",
                traduccion = null
            )
        )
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
