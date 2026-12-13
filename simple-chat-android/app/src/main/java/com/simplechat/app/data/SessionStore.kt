package com.simplechat.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "session")

private val KEY_TOKEN = stringPreferencesKey("token")
private val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
private val KEY_DEVICE_ID = stringPreferencesKey("device_id")
private val KEY_USER_ID = stringPreferencesKey("user_id")
private val KEY_USERNAME = stringPreferencesKey("username")
private val KEY_NICKNAME = stringPreferencesKey("nickname")
private val KEY_EXPIRES_AT = longPreferencesKey("access_expires_at")

data class Session(
    val token: String,
    val refreshToken: String,
    val deviceId: String,
    val userId: String,
    val username: String,
    val nickname: String?,
    val accessExpiresAt: Long,
)

/**
 * 登录态存储：access + refresh + deviceId 持久化，内存副本供 OkHttp 拦截器同步读取。
 */
class SessionStore(private val context: Context) {

    @Volatile
    var current: Session? = null
        private set

    val session: Flow<Session?> = context.sessionDataStore.data.map { preferences ->
        val token = preferences[KEY_TOKEN] ?: return@map null
        val refreshToken = preferences[KEY_REFRESH_TOKEN] ?: return@map null
        val deviceId = preferences[KEY_DEVICE_ID] ?: return@map null
        Session(
            token = token,
            refreshToken = refreshToken,
            deviceId = deviceId,
            userId = preferences[KEY_USER_ID].orEmpty(),
            username = preferences[KEY_USERNAME].orEmpty(),
            nickname = preferences[KEY_NICKNAME],
            accessExpiresAt = preferences[KEY_EXPIRES_AT] ?: 0L,
        )
    }

    suspend fun save(session: Session) {
        current = session
        context.sessionDataStore.edit { preferences ->
            preferences[KEY_TOKEN] = session.token
            preferences[KEY_REFRESH_TOKEN] = session.refreshToken
            preferences[KEY_DEVICE_ID] = session.deviceId
            preferences[KEY_USER_ID] = session.userId
            preferences[KEY_USERNAME] = session.username
            session.nickname?.let { preferences[KEY_NICKNAME] = it } ?: preferences.remove(KEY_NICKNAME)
            preferences[KEY_EXPIRES_AT] = session.accessExpiresAt
        }
    }

    suspend fun clear() {
        current = null
        context.sessionDataStore.edit { preferences ->
            preferences.remove(KEY_TOKEN)
            preferences.remove(KEY_REFRESH_TOKEN)
            preferences.remove(KEY_USER_ID)
            preferences.remove(KEY_USERNAME)
            preferences.remove(KEY_NICKNAME)
            preferences.remove(KEY_EXPIRES_AT)
        }
    }

    suspend fun deviceId(): String {
        val stored = context.sessionDataStore.data.first()[KEY_DEVICE_ID]
        if (!stored.isNullOrBlank()) {
            return stored
        }
        val generated = UUID.randomUUID().toString()
        context.sessionDataStore.edit { it[KEY_DEVICE_ID] = generated }
        return generated
    }

    fun updateCurrent(session: Session?) {
        current = session
    }
}
