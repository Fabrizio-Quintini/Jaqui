package com.example.jaqui.repository

import com.example.jaqui.data.local.JaquiDataStore
import com.example.jaqui.data.remote.ApiConfig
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

/**
 * El vocabulario incluido es la fuente principal. DataStore conserva una copia
 * para el caso, poco probable, de que fallara la escritura del catálogo.
 */
class ContenidoRepositoryImpl(
    private val almacenamiento: JaquiDataStore,
    traduccionFactory: () -> TraduccionRepository = {
        TraduccionRepositoryImpl(ApiConfig.googleTranslateApi, ApiConfig.myMemoryApi)
    }
) : ContenidoRepository {

    /**
     * Los clientes Retrofit se crean solo cuando se pide una traducción.
     * Crearlos al abrir Tarjetas provocaba un ClassCastException con R8 en release.
     */
    private val traduccion: TraduccionRepository by lazy(traduccionFactory)

    constructor(
        almacenamiento: JaquiDataStore,
        traduccion: TraduccionRepository
    ) : this(almacenamiento, { traduccion })

    override suspend fun obtenerPalabras(): Result<PalabrasResultado> = try {
        val palabras = VocabularioTransporte.palabras
        almacenamiento.guardarPalabras(palabras)
        Result.success(PalabrasResultado(palabras, "vocabulario incluido"))
    } catch (e: Exception) {
        val cache = almacenamiento.obtenerPalabrasCache()
        Result.success(
            PalabrasResultado(
                cache.ifEmpty { VocabularioTransporte.palabras },
                "caché DataStore (sin conexión)"
            )
        )
    }

    override suspend fun obtenerTraduccion(turco: String): Result<TraduccionResponse> =
        traduccion.obtenerTraduccion(turco)
}
