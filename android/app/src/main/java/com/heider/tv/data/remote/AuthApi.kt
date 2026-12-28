package com.heider.tv.data.remote

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

data class AuthBody(val username: String, val password: String)
data class LoginResponse(
    val access_token: String,
    val token_type: String,
    val username: String,
    val is_admin: Boolean
)
data class RegisterResponse(val message: String, val is_admin: Boolean)

interface AuthApi {
    @POST("auth/login")
    suspend fun login(@Body body: AuthBody): Response<LoginResponse>

    @POST("auth/register")
    suspend fun register(@Body body: AuthBody): Response<RegisterResponse>

    companion object {
        fun create(baseUrl: String): AuthApi {
            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(AuthApi::class.java)
        }
    }
}
