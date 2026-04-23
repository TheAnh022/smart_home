package com.example.smartphoneiot.api

import android.content.Context
import com.example.smartphoneiot.BuildConfig
import com.example.smartphoneiot.model.RefreshResponse
import com.example.smartphoneiot.utils.SessionManager
import com.google.gson.Gson
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    val instance: ApiService by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY
                    else HttpLoggingInterceptor.Level.NONE
        }
        val clientBuilder = OkHttpClient.Builder()
        appContext?.let { clientBuilder.addInterceptor(TokenInterceptor(it)) }
        clientBuilder.addInterceptor(logging)

        Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(clientBuilder.build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    private class TokenInterceptor(private val context: Context) : Interceptor {
        private val gson = Gson()

        override fun intercept(chain: Interceptor.Chain): Response {
            val original = chain.request()
            val response = chain.proceed(original)

            val path = original.url.encodedPath
            if ((response.code != 401 && response.code != 403)
                || path.contains("auth/refresh")
                || path.contains("auth/login")) {
                return response
            }

            val session = SessionManager(context)
            val refreshToken = session.getRefreshToken() ?: return response
            val newTokens = tryRefresh(refreshToken) ?: return response

            session.saveToken(newTokens.token)
            session.saveRefreshToken(newTokens.refreshToken)

            response.close()
            return chain.proceed(
                original.newBuilder()
                    .header("Authorization", "Bearer ${newTokens.token}")
                    .build()
            )
        }

        private fun tryRefresh(refreshToken: String): RefreshResponse? = try {
            val body = """{"refreshToken":"$refreshToken"}"""
                .toRequestBody("application/json".toMediaType())
            val req = Request.Builder()
                .url("${BuildConfig.BASE_URL}api/auth/refresh")
                .post(body)
                .build()
            val resp = OkHttpClient().newCall(req).execute()
            if (!resp.isSuccessful) null
            else gson.fromJson(resp.body?.string(), RefreshResponse::class.java)
        } catch (_: Exception) { null }
    }
}
