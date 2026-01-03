package com.example.mycalc.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.vaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "vault")

class VaultDataStore(context: Context) {

    private val dataStore = context.vaultDataStore

    companion object {
        val SECRET_CODE_KEY = stringPreferencesKey("secret_code")
        val ONBOARDING_COMPLETED_KEY = booleanPreferencesKey("onboarding_completed")
    }

    fun getSecretCode() = dataStore.data.map {
        it[SECRET_CODE_KEY]
    }

    suspend fun saveSecretCode(code: String) {
        dataStore.edit {
            it[SECRET_CODE_KEY] = code
        }
    }

    fun isOnboardingCompleted() = dataStore.data.map {
        it[ONBOARDING_COMPLETED_KEY] ?: false
    }

    suspend fun setOnboardingCompleted() {
        dataStore.edit {
            it[ONBOARDING_COMPLETED_KEY] = true
        }
    }
}