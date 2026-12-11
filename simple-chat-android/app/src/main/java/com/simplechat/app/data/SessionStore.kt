package com.simplechat.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "session")

private val KEY_TOKEN = stringPreferencesKey("token")
private val KEY_USER_ID = stringPreferencesKey("user_id")
private val KEY_USERNAME = stringPreferencesKey("username")
private val KEY_NICKNAME = stringPreferencesKey("nickname")

data class Session(
    val token: String,
    val userId: String,
    val username: String,
    val nickname: String?,
)

/**
 * 登录态存储：DataStore 持久化，内存副本供 OkHttp 拦截器同步读取。
 */
class SessionStore(private val context: Context) {

    @Volatile
    var current: Session? = null
        private set

    val session: Flow<Session?> = context.sessionDataStore.data.map { preferences ->
        val token = preferences[KEY_TOKEN] ?: return@map null
        Session(
            token = token,
            userId = preferences[KEY_USER_ID].orEmpty(),
            username = preferences[KEY_USERNAME].orEmpty(),
            nickname = preferences[KEY_NICKNAME],
        )
    }

    suspend fun save(session: Session) {
        current = session
        context.sessionDataStore.edit { preferences ->
            preferences[KEY_TOKEN] = session.token
            preferences[KEY_USER_ID] = session.userId
            preferences[KEY_USERNAME] = session.username
            session.nickname?.let { preferences[KEY_NICKNAME] = it } ?: preferences.remove(KEY_NICKNAME)
        }
    }

    suspend fun clear() {
        current = null
        context.sessionDataStore.edit { it.clear() }
    }

    fun updateCurrent(session: Session?) {
        current = session
    }
}
