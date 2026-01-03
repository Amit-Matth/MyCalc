package com.example.mycalc.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "history")

class HistoryDataStore(context: Context) {

    private val dataStore = context.dataStore

    companion object {
        val HISTORY_KEY = stringPreferencesKey("history_key")
    }

    fun getHistory() = dataStore.data.map {
        val json = it[HISTORY_KEY] ?: "[]"
        Json.decodeFromString<List<HistoryItem>>(json)
    }

    suspend fun saveHistory(history: List<HistoryItem>) {
        dataStore.edit {
            it[HISTORY_KEY] = Json.encodeToString(history)
        }
    }
}