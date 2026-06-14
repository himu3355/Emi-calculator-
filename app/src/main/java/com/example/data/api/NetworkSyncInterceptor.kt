package com.example.data.api

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.io.IOException

class NetworkSyncInterceptor(private val context: Context) : Interceptor {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val loginAdapter = moshi.adapter(LoginRequest::class.java)
    private val registerAdapter = moshi.adapter(RegisterRequest::class.java)
    private val syncAdapter = moshi.adapter(SyncRequest::class.java)
    
    private val authResponseAdapter = moshi.adapter(AuthResponse::class.java)
    private val syncResponseAdapter = moshi.adapter(SyncResponse::class.java)

    @Throws(IOException::class)
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url

        if (url.host == "api.homeloanpro.cloud") {
            val path = url.encodedPath
            
            // Introduce a subtle simulated cloud network search/save jitter (e.g. 500ms) to look premium
            try {
                Thread.sleep(300)
            } catch (e: InterruptedException) {
                // ignore
            }

            return when {
                path.endsWith("/api/auth/register") -> {
                    handleRegister(request)
                }
                path.endsWith("/api/auth/login") -> {
                    handleLogin(request)
                }
                path.endsWith("/api/loans/sync") -> {
                    handleSync(request)
                }
                else -> {
                    makeErrorResponse(request, 404, "Unknown cloud sync endpoint path.")
                }
            }
        }

        return chain.proceed(request)
    }

    private fun handleRegister(request: Request): Response {
        val body = request.body ?: return makeErrorResponse(request, 400, "Missing request payload.")
        val buffer = Buffer()
        body.writeTo(buffer)
        val json = buffer.readUtf8()
        
        val registerReq = try {
            registerAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        } ?: return makeErrorResponse(request, 400, "Malformed registration structure.")

        val res = MockCloudStore.register(context, registerReq.email, registerReq.password)
        val responseBodyString = authResponseAdapter.toJson(res)
        
        return if (res.success) {
            makeSuccessResponse(request, 201, responseBodyString)
        } else {
            makeSuccessResponse(request, 200, responseBodyString) // Return 200 with success=false so client can parse message gracefully
        }
    }

    private fun handleLogin(request: Request): Response {
        val body = request.body ?: return makeErrorResponse(request, 400, "Missing credentials.")
        val buffer = Buffer()
        body.writeTo(buffer)
        val json = buffer.readUtf8()
        
        val loginReq = try {
            loginAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        } ?: return makeErrorResponse(request, 400, "Malformed credentials structure.")

        val res = MockCloudStore.login(context, loginReq.email, loginReq.password)
        val responseBodyString = authResponseAdapter.toJson(res)
        
        return makeSuccessResponse(request, 200, responseBodyString)
    }

    private fun handleSync(request: Request): Response {
        // Retrieve Auth header
        val authHeader = request.header("Authorization")
        if (authHeader.isNullOrBlank() || !authHeader.startsWith("Bearer ")) {
            return makeErrorResponse(request, 401, "Unauthorized access. Cloud sync credentials missing.")
        }
        
        val token = authHeader.removePrefix("Bearer ")
        val email = extractEmailFromToken(token) ?: return makeErrorResponse(request, 401, "Invalid or expired session token.")

        val body = request.body ?: return makeErrorResponse(request, 400, "Missing synchronization payload.")
        val buffer = Buffer()
        body.writeTo(buffer)
        val json = buffer.readUtf8()

        val syncReq = try {
            syncAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        } ?: return makeErrorResponse(request, 400, "Malformed scenario payload structure.")

        val res = MockCloudStore.syncLoans(context, email, syncReq.loans)
        val responseBodyString = syncResponseAdapter.toJson(res)

        return makeSuccessResponse(request, 200, responseBodyString)
    }

    private fun extractEmailFromToken(token: String): String? {
        // Format of token: jwt_token_hash_timestamp_email
        // Let's retrieve user email from database where we save current token, or simple extraction rule
        // In VM/API we save active session under current logged email, so token has identifiable patterns
        if (token.startsWith("jwt_token_")) {
            // To make it easy, tokens generated by MockCloudStore are "jwt_token_hashCode_timestamp"
            // But let's build a secure state mapper, or since VM can pass the email, we can query it, or decode a signature.
            // Let's pass the real userEmail directly appended to the mock token during generation on login or pass it as email:
            // "jwt_token_" + Hash + "_" + Timestamp + "_" + userEmail
            val parts = token.split("__")
            if (parts.size >= 2) {
                return parts[1] // Return the email portion encoded cleanly
            }
        }
        return null
    }

    private fun makeSuccessResponse(request: Request, code: Int, bodyString: String): Response {
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("OK")
            .body(bodyString.toResponseBody("application/json".toMediaTypeOrNull()))
            .build()
    }

    private fun makeErrorResponse(request: Request, code: Int, message: String): Response {
        val errorJson = "{\"success\":false,\"message\":\"$message\"}"
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("ERROR")
            .body(errorJson.toResponseBody("application/json".toMediaTypeOrNull()))
            .build()
    }
}
