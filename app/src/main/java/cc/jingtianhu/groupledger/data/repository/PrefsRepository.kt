package cc.jingtianhu.groupledger.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class PrefsRepository @Inject constructor(@ApplicationContext private val context: Context) {

    private val authTokenKey = stringPreferencesKey("auth_token")
    private val userIdKey = stringPreferencesKey("user_id")
    private val usernameKey = stringPreferencesKey("username")

    fun getToken(): Flow<String?> {
        return context.dataStore.data.map { preferences ->
            preferences[authTokenKey]
        }
    }

    suspend fun saveToken(token: String) {
        context.dataStore.edit { settings ->
            settings[authTokenKey] = token
        }
    }

    suspend fun clearToken() {
        context.dataStore.edit { settings ->
            settings.remove(authTokenKey)
        }
    }

    fun getUserId(): Flow<Int?> {
        return context.dataStore.data.map { preferences ->
            preferences[userIdKey]?.toIntOrNull()
        }
    }

    suspend fun saveUserId(userId: Int) {
        context.dataStore.edit { settings ->
            settings[userIdKey] = userId.toString()
        }
    }

    fun getUsername(): Flow<String?> {
        return context.dataStore.data.map { preferences ->
            preferences[usernameKey]
        }
    }

    suspend fun saveUsername(username: String) {
        context.dataStore.edit { settings ->
            settings[usernameKey] = username
        }
    }

    suspend fun clearUserData() {
        context.dataStore.edit { settings ->
            settings.remove(authTokenKey)
            settings.remove(userIdKey)
            settings.remove(usernameKey)
        }
    }
}
