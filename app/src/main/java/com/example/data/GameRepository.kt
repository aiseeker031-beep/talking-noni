package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.PersistedGameData
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.gameDataStore by preferencesDataStore(name = "talking_milo_save")

class GameRepository(private val context: Context) {

    private val saveKey = stringPreferencesKey("persisted_game_json_v1")

    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(PersistedGameData::class.java)

    suspend fun loadGame(): PersistedGameData {
        return runCatching {
            val raw = context.gameDataStore.data.map { prefs -> prefs[saveKey] }.first()
            if (raw.isNullOrBlank()) {
                PersistedGameData()
            } else {
                adapter.fromJson(raw) ?: PersistedGameData()
            }
        }.getOrElse { PersistedGameData() }
    }

    suspend fun saveGame(data: PersistedGameData) {
        runCatching {
            val json = adapter.toJson(data.copy(lastUpdatedMillis = System.currentTimeMillis()))
            context.gameDataStore.edit { prefs ->
                prefs[saveKey] = json
            }
        }
    }
}
