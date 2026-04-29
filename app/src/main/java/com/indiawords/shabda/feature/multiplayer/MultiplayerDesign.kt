package com.indiawords.shabda.feature.multiplayer

import com.indiawords.shabda.feature.multiplayer.data.FirebaseCollections
import com.indiawords.shabda.feature.multiplayer.data.FirebaseFields

data class MultiplayerFlowStep(
    val title: String,
    val detail: String,
)

object MultiplayerDesign {
    val flow: List<MultiplayerFlowStep> = listOf(
        MultiplayerFlowStep(
            title = "Create Invite",
            detail = "Create invite and pending match, then share a link with the invite id.",
        ),
        MultiplayerFlowStep(
            title = "Authenticate",
            detail = "Ensure the invited player is authenticated before joining the pending match.",
        ),
        MultiplayerFlowStep(
            title = "Join Match",
            detail = "Add player two into the match players collection and activate the match.",
        ),
        MultiplayerFlowStep(
            title = "Take Turn",
            detail = "Only the currentTurnUserId may submit a move for the active match version.",
        ),
        MultiplayerFlowStep(
            title = "Sync State",
            detail = "Write the canonical board, score, and turn state back to Firestore.",
        ),
        MultiplayerFlowStep(
            title = "Finish Match",
            detail = "Mark the winner, update status, and keep turn history for replay and audit.",
        ),
    )

    val firestorePathSummary: List<String> = listOf(
        FirebaseCollections.USERS,
        FirebaseCollections.INVITES,
        FirebaseCollections.MATCHES,
        FirebaseCollections.MATCHES + "/{matchId}/" + FirebaseCollections.PLAYERS,
        FirebaseCollections.MATCHES + "/{matchId}/" + FirebaseCollections.TURNS,
        FirebaseCollections.MATCHES + "/{matchId}/" + FirebaseCollections.EVENTS,
    )

    val criticalFields: List<String> = listOf(
        FirebaseFields.STATUS,
        FirebaseFields.BOARD_STATE,
        FirebaseFields.SCORE_STATE,
        FirebaseFields.TURN_STATE,
        FirebaseFields.VERSION,
    )
}
