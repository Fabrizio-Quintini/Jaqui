package com.example.jaqui.data.remote

import com.example.jaqui.data.remote.dto.CuentaResponse
import com.example.jaqui.data.remote.dto.LoginRequest
import com.example.jaqui.data.remote.dto.RegisterRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface AuthApiService {

    @GET("health")
    suspend fun health(): retrofit2.Response<com.example.jaqui.data.remote.dto.HealthResponse>

    @POST("register")
    suspend fun register(@Body request: RegisterRequest): retrofit2.Response<CuentaResponse>

    @POST("login")
    suspend fun login(@Body request: LoginRequest): retrofit2.Response<CuentaResponse>
}
