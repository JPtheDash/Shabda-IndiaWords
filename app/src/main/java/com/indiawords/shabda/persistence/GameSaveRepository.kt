package com.indiawords.shabda.persistence

import com.indiawords.shabda.persistence.model.GameSaveSnapshot
import kotlinx.coroutines.flow.Flow

interface GameSaveRepository {
    val savedGame: Flow<GameSaveSnapshot?>

    suspend fun save(snapshot: GameSaveSnapshot)

    suspend fun clear()
}
