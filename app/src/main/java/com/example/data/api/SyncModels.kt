package com.example.data.api

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class RegisterRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    val email: String,
    val token: String?,
    val success: Boolean,
    val message: String
)

@JsonClass(generateAdapter = true)
data class CloudLoan(
    val title: String,
    val principal: Double,
    val interestRate: Double,
    val tenureYears: Int,
    val taxRate: Double,
    val currency: String,
    val timestamp: Long
)

@JsonClass(generateAdapter = true)
data class SyncRequest(
    val loans: List<CloudLoan>
)

@JsonClass(generateAdapter = true)
data class SyncResponse(
    val activeCloudLoans: List<CloudLoan>,
    val success: Boolean,
    val message: String
)
