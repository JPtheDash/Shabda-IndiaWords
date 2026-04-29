package com.indiawords.shabda.feature.multiplayer.model

import kotlinx.serialization.Serializable

@Serializable
enum class MatchStatus {
    PENDING,
    ACTIVE,
    COMPLETED,
    ABANDONED,
}

@Serializable
enum class PlayerConnectionState {
    ONLINE,
    OFFLINE,
    LEFT,
}

@Serializable
data class MatchBoardState(
    val rows: Int,
    val cols: Int,
    val tiles: List<String>,
    val seed: Long,
    val version: Int,
)

@Serializable
data class MatchScoreState(
    val playerScores: Map<String, Int>,
    val targetScore: Int,
)

@Serializable
data class MatchTurnState(
    val currentTurnUserId: String,
    val turnNumber: Int,
    val turnDeadlineAtEpochMillis: Long? = null,
    val lastMoveWord: String? = null,
    val lastMoveScore: Int = 0,
)

@Serializable
data class MatchPlayer(
    val userId: String,
    val displayName: String,
    val joinedAtEpochMillis: Long,
    val isReady: Boolean,
    val isWinner: Boolean = false,
    val connectionState: PlayerConnectionState = PlayerConnectionState.ONLINE,
)

@Serializable
data class MultiplayerMatch(
    val matchId: String,
    val status: MatchStatus,
    val createdBy: String,
    val languageCode: String,
    val levelId: String,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val winnerUserId: String? = null,
    val boardState: MatchBoardState,
    val scoreState: MatchScoreState,
    val turnState: MatchTurnState,
)

@Serializable
data class MatchInvite(
    val inviteId: String,
    val createdBy: String,
    val matchId: String,
    val languageCode: String,
    val levelId: String,
    val createdAtEpochMillis: Long,
    val expiresAtEpochMillis: Long,
    val status: MatchStatus = MatchStatus.PENDING,
)

@Serializable
data class TurnMove(
    val turnNumber: Int,
    val userId: String,
    val selectedPath: List<Int>,
    val formedWord: String,
    val moveScore: Int,
    val boardVersion: Int,
    val createdAtEpochMillis: Long,
)

@Serializable
data class MatchEvent(
    val type: String,
    val payload: Map<String, String>,
    val createdAtEpochMillis: Long,
    val userId: String,
)
