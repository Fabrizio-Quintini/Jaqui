package com.example.jaqui.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Clientes HTTPS para las únicas APIs externas que consume la app.
 * Ya no hay URLs locales: el vocabulario y los usuarios viven dentro del dispositivo.
 */
object ApiConfig {

    private val cliente: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(cliente)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val googleTranslateApi: GoogleTranslateApiService by lazy {
        retrofit("https://translate.googleapis.com/").create(GoogleTranslateApiService::class.java)
    }

    val myMemoryApi: MyMemoryApiService by lazy {
        retrofit("https://api.mymemory.translated.net/").create(MyMemoryApiService::class.java)
    }
}
