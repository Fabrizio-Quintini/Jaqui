package com.example.jaqui.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiConfig {

    // 10.0.2.2 es el host vista desde el emulador de Android.
    // Para un dispositivo físico, reemplazar por la IP de la PC en la misma red.
    const val AUTH_BASE_URL = "http://10.0.2.2:8080/"
    const val CONTENIDO_BASE_URL = "http://10.0.2.2:8081/"

    private val cliente: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(2, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }

    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(cliente)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val authApi: AuthApiService by lazy {
        retrofit(AUTH_BASE_URL).create(AuthApiService::class.java)
    }

    val contenidoApi: ContenidoApiService by lazy {
        retrofit(CONTENIDO_BASE_URL).create(ContenidoApiService::class.java)
    }
}
