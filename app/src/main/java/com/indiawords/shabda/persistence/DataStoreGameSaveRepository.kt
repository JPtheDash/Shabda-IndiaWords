package com.indiawords.shabda.persistence

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.indiawords.shabda.persistence.model.GameSaveSnapshot
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val GameSaveDataStoreName = "game_save_store"
private val Context.gameSaveDataStore: DataStore<Preferences> by preferencesDataStore(
    name = GameSaveDataStoreName,
)

class DataStoreGameSaveRepository(
    context: Context,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    },
) : GameSaveRepository {
    private val dataStore = context.gameSaveDataStore

    override val savedGame: Flow<GameSaveSnapshot?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[SavedGameKey]?.let { encoded ->
                runCatching {
                    json.decodeFromString<GameSaveSnapshot>(encoded)
                }.getOrNull()
            }
        }

    override suspend fun save(snapshot: GameSaveSnapshot) {
        dataStore.edit { preferences ->
            preferences[SavedGameKey] = json.encodeToString(snapshot)
        }
    }

    override suspend fun clear() {
        dataStore.edit { preferences ->
            preferences.remove(SavedGameKey)
        }
    }

    private companion object {
        val SavedGameKey = stringPreferencesKey("saved_game_snapshot")
    }
}
