# Multiplayer Design

This project now includes a Firebase-ready turn-based multiplayer structure for `Play With Friend`.

## Collections

- `users`
- `invites`
- `matches`
- `matches/{matchId}/players`
- `matches/{matchId}/turns`
- `matches/{matchId}/events`

## Match model

- `status`
- `createdBy`
- `languageCode`
- `levelId`
- `boardState`
- `scoreState`
- `turnState`
- `winnerUserId`
- `version`

## Flow

1. Player A creates invite and pending match.
2. App shares invite link.
3. Player B opens link and authenticates.
4. Match changes from `PENDING` to `ACTIVE`.
5. Only `currentTurnUserId` can submit a turn.
6. Canonical board and score are synced after each move.
7. Winner is recorded when target score or end condition is reached.

## Current integration status

Implemented in codebase:

- Firebase-ready models
- repository contracts
- collection/field constants
- invite link generator
- multiplayer flow documentation

Not yet implemented:

- Firebase SDK wiring
- Firestore transactions
- Firebase Authentication screens
- Cloud Functions validation
- push notifications
