package com.simplechat.app.data

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.simplechat.app.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * REST 客户端。主机地址来自 gradle.properties 的 serverHost，方便手机用局域网调试。
 */
class ApiClient(private val sessionStore: SessionStore) {

    val gson: Gson = GsonBuilder().create()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val token = sessionStore.current?.token
            val request = if (token.isNullOrBlank()) {
                chain.request()
            } else {
                chain.request().newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            }
            chain.proceed(request)
        }
        .build()

    val api: ApiService = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(ApiService::class.java)

    companion object {
        val BASE_URL = "http://${BuildConfig.SERVER_HOST}:8080/"
        val WS_URL = "ws://${BuildConfig.SERVER_HOST}:8081/ws"
    }
}
