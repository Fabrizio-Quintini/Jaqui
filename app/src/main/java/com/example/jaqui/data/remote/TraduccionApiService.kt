package com.example.jaqui.data.remote

import com.example.jaqui.data.remote.dto.MyMemoryResponse
import com.google.gson.JsonElement
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

/** Endpoint público no oficial de Google Translate: la respuesta es un arreglo anidado. */
interface GoogleTranslateApiService {

    @GET("translate_a/single")
    suspend fun traducir(
        @Query("client") client: String = "gtx",
        @Query("sl") sl: String = "tr",
        @Query("tl") tl: String = "es",
        @Query("dt") dt: String = "t",
        @Query("q") texto: String
    ): Response<JsonElement>
}

/** Respaldo oficial con formato JSON simple. */
interface MyMemoryApiService {

    @GET("get")
    suspend fun traducir(
        @Query("q") texto: String,
        @Query("langpair") langpair: String = "tr|es"
    ): Response<MyMemoryResponse>
}
