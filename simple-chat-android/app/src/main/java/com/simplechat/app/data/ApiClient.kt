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

    private val refreshApi: RefreshApi = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()
        )
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(RefreshApi::class.java)

    val tokenRefresher = TokenRefresher(sessionStore, refreshApi)

    val okHttpClient = OkHttpClient.Builder()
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
        .authenticator(AuthAuthenticator(sessionStore, tokenRefresher))
        .build()

    fun mediaUrl(fileId: String): String = BASE_URL + "api/media/" + fileId

    val api: ApiService = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(ApiService::class.java)

    /**
     * 取可用的 access token；过期或强制时先刷新。刷新失败返回 null，仅在凭证明确失效时清空登录态。
     */
    suspend fun ensureValidAccessToken(forceRefresh: Boolean = false): String? {
        val session = sessionStore.current ?: return null
        if (!forceRefresh
            && session.accessExpiresAt - System.currentTimeMillis() > EXPIRY_SKEW_MILLIS
        ) {
            return session.token
        }
        return tokenRefresher.refresh()?.token
    }

    companion object {
        const val BASE_URL = "http://${BuildConfig.SERVER_HOST}:8080/"
        const val WS_URL = "ws://${BuildConfig.SERVER_HOST}:8081/ws"
        private const val EXPIRY_SKEW_MILLIS = 60_000L
    }
}
