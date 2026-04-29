package com.indiawords.shabda.persistence.model

import kotlinx.serialization.Serializable

@Serializable
data class SavedTile(
    val id: String,
    val letter: String,
)

@Serializable
data class GameSaveSnapshot(
    val currentLevel: Int,
    val score: Int,
    val grid: List<SavedTile>,
)
