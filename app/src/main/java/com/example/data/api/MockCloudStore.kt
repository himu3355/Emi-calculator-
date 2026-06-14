package com.example.data.api

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object MockCloudStore {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val cloudLoanListAdapter = moshi.adapter<List<CloudLoan>>(
        Types.newParameterizedType(List::class.java, CloudLoan::class.java)
    )

    private fun getPrefs(context: Context) =
        context.getSharedPreferences("mock_cloud_server_db", Context.MODE_PRIVATE)

    @Synchronized
    fun register(context: Context, email: String, pass: String): AuthResponse {
        val prefs = getPrefs(context)
        if (email.isBlank() || pass.length < 4) {
            return AuthResponse(email, null, false, "Invalid email or weak password. Min 4 characters.")
        }

        val key = "user_$email"
        if (prefs.contains(key)) {
            return AuthResponse(email, null, false, "Account already exists with this email.")
        }

        prefs.edit().putString(key, pass).apply()
        val dummyToken = "jwt_token_${System.currentTimeMillis()}__$email"
        return AuthResponse(email, dummyToken, true, "Registration successful!")
    }

    @Synchronized
    fun login(context: Context, email: String, pass: String): AuthResponse {
        val prefs = getPrefs(context)
        val key = "user_$email"
        if (!prefs.contains(key)) {
            return AuthResponse(email, null, false, "No registered account found with this email.")
        }

        val storedPass = prefs.getString(key, null)
        if (storedPass != pass) {
            return AuthResponse(email, null, false, "Incorrect password. Please try again.")
        }

        val dummyToken = "jwt_token_${System.currentTimeMillis()}__$email"
        return AuthResponse(email, dummyToken, true, "Login successful!")
    }

    @Synchronized
    fun getLoansForUser(context: Context, email: String): List<CloudLoan> {
        val prefs = getPrefs(context)
        val loansKey = "loans_$email"
        val json = prefs.getString(loansKey, null) ?: return emptyList()
        return try {
            cloudLoanListAdapter.fromJson(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun syncLoans(context: Context, email: String, clientLoans: List<CloudLoan>): SyncResponse {
        val prefs = getPrefs(context)
        val loansKey = "loans_$email"
        
        // Fetch existing cloud loans
        val currentCloudLoans = getLoansForUser(context, email).toMutableList()

        // Sync Merge Logic: Union by matching title, keeping the newest timestamp
        // If a client loan matches an existing cloud loan title, overwrite if client timestamp is newer.
        // Otherwise append if the title is new.
        for (clientLoan in clientLoans) {
            val matchedIndex = currentCloudLoans.indexOfFirst { it.title.equals(clientLoan.title, ignoreCase = true) }
            if (matchedIndex != -1) {
                val cloudLoan = currentCloudLoans[matchedIndex]
                if (clientLoan.timestamp > cloudLoan.timestamp) {
                    currentCloudLoans[matchedIndex] = clientLoan
                }
            } else {
                currentCloudLoans.add(clientLoan)
            }
        }

        // Persist updated list to our mock cloud
        val json = cloudLoanListAdapter.toJson(currentCloudLoans)
        prefs.edit().putString(loansKey, json).apply()

        return SyncResponse(
            activeCloudLoans = currentCloudLoans,
            success = true,
            message = "Synchronization completed. ${currentCloudLoans.size} profiles are backed up."
        )
    }
}
