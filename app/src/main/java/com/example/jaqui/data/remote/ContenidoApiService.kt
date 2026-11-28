package com.example.jaqui.data.remote

import com.example.jaqui.data.remote.dto.HealthResponse
import com.example.jaqui.data.remote.dto.PalabraRemote
import com.example.jaqui.data.remote.dto.TraduccionResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface ContenidoApiService {

    @GET("health")
    suspend fun health(): Response<HealthResponse>

    @GET("palabras")
    suspend fun getPalabras(): Response<List<PalabraRemote>>

    @GET("traduccion")
    suspend fun getTraduccion(@Query("turco") turco: String): Response<TraduccionResponse>
}
