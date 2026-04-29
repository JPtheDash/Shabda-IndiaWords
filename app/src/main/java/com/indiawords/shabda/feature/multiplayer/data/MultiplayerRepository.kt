package com.indiawords.shabda.feature.multiplayer.data

import com.indiawords.shabda.feature.multiplayer.model.MatchInvite
import com.indiawords.shabda.feature.multiplayer.model.MatchPlayer
import com.indiawords.shabda.feature.multiplayer.model.MatchStatus
import com.indiawords.shabda.feature.multiplayer.model.MultiplayerMatch
import com.indiawords.shabda.feature.multiplayer.model.TurnMove
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    suspend fun signInAnonymously(): String

    fun currentUserId(): String?
}

interface MultiplayerRepository {
    fun observeMatch(matchId: String): Flow<MultiplayerMatch?>

    fun observePlayers(matchId: String): Flow<List<MatchPlayer>>

    suspend fun createInvite(
        languageCode: String,
        levelId: String,
        targetScore: Int,
    ): MatchInvite

    suspend fun getInvite(inviteId: String): MatchInvite?

    suspend fun acceptInvite(inviteId: String): MultiplayerMatch

    suspend fun submitTurn(
        matchId: String,
        move: TurnMove,
    ): MultiplayerMatch

    suspend fun leaveMatch(matchId: String)

    suspend fun updateMatchStatus(matchId: String, status: MatchStatus)
}
