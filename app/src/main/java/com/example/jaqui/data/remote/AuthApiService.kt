package com.example.jaqui.data.remote

import com.example.jaqui.data.remote.dto.CuentaResponse
import com.example.jaqui.data.remote.dto.LoginRequest
import com.example.jaqui.data.remote.dto.RegisterRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApiService {

    @POST("register")
    suspend fun register(@Body request: RegisterRequest): Response<CuentaResponse>

    @POST("login")
    suspend fun login(@Body request: LoginRequest): Response<CuentaResponse>
}
