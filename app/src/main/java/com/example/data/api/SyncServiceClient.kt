package com.example.data.api

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class SyncServiceClient(context: Context) {

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(NetworkSyncInterceptor(context.applicationContext))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://api.homeloanpro.cloud/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val api: LoanSyncApi = retrofit.create(LoanSyncApi::class.java)

    suspend fun registerUser(email: String, pass: String): AuthResponse {
        return try {
            val response = api.register(RegisterRequest(email, pass))
            if (response.isSuccessful) {
                response.body() ?: AuthResponse(email, null, false, "Server returned empty response.")
            } else {
                AuthResponse(email, null, false, "Network error: ${response.code()}")
            }
        } catch (e: Exception) {
            AuthResponse(email, null, false, "Failed to connect to synchronization server: ${e.localizedMessage}")
        }
    }

    suspend fun loginUser(email: String, pass: String): AuthResponse {
        return try {
            val response = api.login(LoginRequest(email, pass))
            if (response.isSuccessful) {
                response.body() ?: AuthResponse(email, null, false, "Server returned empty response.")
            } else {
                AuthResponse(email, null, false, "Network error: ${response.code()}")
            }
        } catch (e: Exception) {
            AuthResponse(email, null, false, "Failed to connect to synchronization server: ${e.localizedMessage}")
        }
    }

    suspend fun synchronizeLoans(token: String, clientLoans: List<CloudLoan>): SyncResponse {
        return try {
            val r = api.syncLoans("Bearer $token", SyncRequest(clientLoans))
            if (r.isSuccessful) {
                r.body() ?: SyncResponse(emptyList(), false, "Cloud sync body empty.")
            } else {
                SyncResponse(emptyList(), false, "Error syncing: HTTP ${r.code()}")
            }
        } catch (e: Exception) {
            SyncResponse(emptyList(), false, "Synchronization interrupted: ${e.localizedMessage}")
        }
    }
}
