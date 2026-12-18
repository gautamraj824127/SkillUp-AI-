package com.example.firebase

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.authSessionDataStore by preferencesDataStore(name = "skillup_auth_session")

interface AuthSessionStore {
    suspend fun isExplicitlySignedOut(): Boolean
    suspend fun setExplicitlySignedOut(value: Boolean)
}

class DataStoreAuthSessionStore(context: Context) : AuthSessionStore {
    private val appContext = context.applicationContext

    override suspend fun isExplicitlySignedOut(): Boolean {
        return runCatching {
            appContext.authSessionDataStore.data.first()[KEY_EXPLICITLY_SIGNED_OUT] ?: false
        }.getOrDefault(false)
    }

    override suspend fun setExplicitlySignedOut(value: Boolean) {
        runCatching {
            appContext.authSessionDataStore.edit { prefs ->
                prefs[KEY_EXPLICITLY_SIGNED_OUT] = value
            }
        }
    }

    companion object {
        private val KEY_EXPLICITLY_SIGNED_OUT = booleanPreferencesKey("explicitly_signed_out")
    }
}
