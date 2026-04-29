package com.indiawords.shabda.feature.online

import android.content.Context
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.indiawords.shabda.engine.dictionary.SupportedLanguage
import com.indiawords.shabda.engine.dictionary.TrieDictionary
import com.indiawords.shabda.engine.dictionary.WordNormalizer
import com.indiawords.shabda.engine.dictionary.WordValidator
import kotlin.random.Random

data class OnlineRoomState(
    val code: String,
    val matchType: String,
    val hostUid: String,
    val hostName: String,
    val guestUid: String,
    val guestName: String,
    val language: SupportedLanguage,
    val boardSize: Int,
    val phase: String,
    val boardTokens: List<String>,
    val currentTargets: List<String>,
    val foundTargets: List<String>,
    val hostCoins: Int,
    val guestCoins: Int,
    val currentPlayerIndex: Int,
    val status: String,
)

private data class OnlineCell(
    val index: Int,
    val token: String,
)

private data class OnlineBoard(
    val cells: List<OnlineCell>,
    val wordPaths: Map<String, List<Int>>,
)

private data class OnlineWordBank(
    val normalizer: WordNormalizer,
    val seedableWords: List<List<String>>,
    val tokenPool: List<String>,
    val dictionary: WordValidator,
    val maxWordTokens: Int,
)

object OnlineRoomService {
    private val auth get() = Firebase.auth
    private val db get() = Firebase.firestore
    private val rooms get() = db.collection("rooms")

    fun ensureSignedIn(
        onReady: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        val current = auth.currentUser
        if (current != null) {
            onReady(current.uid)
            return
        }

        auth.signInAnonymously()
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (uid != null) {
                    onReady(uid)
                } else {
                    onError("Anonymous auth failed.")
                }
            }
            .addOnFailureListener { error ->
                onError(error.message ?: "Anonymous auth failed.")
            }
    }

    fun createRoom(
        context: Context,
        username: String,
        language: SupportedLanguage,
        boardSize: Int,
        matchType: String = "invite",
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        ensureSignedIn(
            onReady = { uid ->
                val bank = loadOnlineWordBank(context, language, boardSize)
                val board = generateOnlineBoard(bank, boardSize)
                val targets = selectOnlineTargetWords(board.wordPaths)
                if (targets.size < 3) {
                    onError("Could not make room board.")
                    return@ensureSignedIn
                }

                val code = generateRoomCode()
                val payload = buildRoomPayload(
                    code = code,
                    hostUid = uid,
                    hostName = username,
                    language = language,
                    boardSize = boardSize,
                    boardTokens = board.cells.map { it.token },
                    currentTargets = targets,
                    matchType = matchType,
                    phase = if (matchType == "quick") "matching" else "lobby",
                    status = if (matchType == "quick") "Finding opponent" else "Waiting for friend",
                )

                rooms.document(code)
                    .set(payload)
                    .addOnSuccessListener { onSuccess(code) }
                    .addOnFailureListener { error ->
                        onError(error.message ?: "Could not create room.")
                    }
            },
            onError = onError,
        )
    }

    fun beginQuickMatch(
        context: Context,
        username: String,
        language: SupportedLanguage,
        boardSize: Int,
        onWaiting: (String) -> Unit,
        onMatched: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        ensureSignedIn(
            onReady = { uid ->
                rooms
                    .whereEqualTo("matchType", "quick")
                    .whereEqualTo("phase", "matching")
                    .get()
                    .addOnSuccessListener { snapshot ->
                        val candidate = snapshot.documents.firstOrNull { document ->
                            document.getString("hostUid") != uid &&
                                document.getString("guestUid").isNullOrBlank() &&
                                document.getString("language") == language.name &&
                                (document.getLong("boardSize")?.toInt() == boardSize)
                        }

                        if (candidate != null) {
                            joinQuickMatch(
                                code = candidate.id,
                                uid = uid,
                                username = username,
                                onSuccess = { onMatched(candidate.id) },
                                onError = onError,
                            )
                        } else {
                            createRoom(
                                context = context,
                                username = username,
                                language = language,
                                boardSize = boardSize,
                                matchType = "quick",
                                onSuccess = onWaiting,
                                onError = onError,
                            )
                        }
                    }
                    .addOnFailureListener { error ->
                        onError(error.message ?: "Could not search for match.")
                    }
            },
            onError = onError,
        )
    }

    fun joinRoom(
        code: String,
        username: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        ensureSignedIn(
            onReady = { uid ->
                val doc = rooms.document(code.uppercase())
                db.runTransaction { txn ->
                    val snap = txn.get(doc)
                    if (!snap.exists()) {
                        throw IllegalStateException("Room not found.")
                    }

                    val guestUid = snap.getString("guestUid").orEmpty()
                    val hostUid = snap.getString("hostUid").orEmpty()
                    if (hostUid == uid) {
                        return@runTransaction
                    }
                    if (guestUid.isNotBlank() && guestUid != uid) {
                        throw IllegalStateException("Room full.")
                    }

                    txn.update(
                        doc,
                        mapOf(
                            "guestUid" to uid,
                            "guestName" to username,
                            "status" to "Both players ready",
                        ),
                    )
                }
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { error ->
                        onError(error.message ?: "Could not join room.")
                    }
            },
            onError = onError,
        )
    }

    fun cancelQuickMatch(
        code: String,
        onDone: () -> Unit = {},
    ) {
        if (code.isBlank()) {
            onDone()
            return
        }

        val doc = rooms.document(code.uppercase())
        db.runTransaction { txn ->
            val snapshot = txn.get(doc)
            if (!snapshot.exists()) {
                return@runTransaction
            }

            val phase = snapshot.getString("phase").orEmpty()
            val matchType = snapshot.getString("matchType").orEmpty()
            if (matchType == "quick" && phase != "playing") {
                txn.delete(doc)
            }
        }.addOnCompleteListener {
            onDone()
        }
    }

    fun observeRoom(
        code: String,
        onUpdate: (OnlineRoomState?) -> Unit,
        onError: (String) -> Unit,
    ): ListenerRegistration {
        return rooms.document(code.uppercase())
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error.message ?: "Room sync failed.")
                    return@addSnapshotListener
                }
                onUpdate(snapshot?.toOnlineRoomState())
            }
    }

    fun startMatch(
        code: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        rooms.document(code.uppercase())
            .update(
                mapOf(
                    "phase" to "playing",
                    "status" to "Match started",
                    "currentPlayerIndex" to 0,
                ),
            )
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { error ->
                onError(error.message ?: "Could not start match.")
            }
    }

    fun submitMove(
        context: Context,
        code: String,
        rawSelection: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val doc = rooms.document(code.uppercase())
        db.runTransaction { txn ->
            val snap = txn.get(doc)
            val state = snap.toOnlineRoomState()
                ?: throw IllegalStateException("Room missing.")

            val bank = loadOnlineWordBank(
                context = context,
                language = state.language,
                boardSize = state.boardSize,
            )
            val board = onlineBoardFromTokens(
                tokens = state.boardTokens,
                boardSize = state.boardSize,
                bank = bank,
            )
            val normalized = bank.normalizer.normalize(rawSelection)
            val currentTargets = state.currentTargets
            val foundTargets = state.foundTargets.toMutableList()
            var nextBoard = board
            var nextTargets = currentTargets
            var nextPlayer = 1 - state.currentPlayerIndex
            var hostCoins = state.hostCoins
            var guestCoins = state.guestCoins
            var status = state.status

            if (normalized in currentTargets && normalized !in foundTargets && normalized in board.wordPaths) {
                val earnedCoins = normalized.length * 10
                if (state.currentPlayerIndex == 0) {
                    hostCoins += earnedCoins
                } else {
                    guestCoins += earnedCoins
                }
                foundTargets += normalized
                nextBoard = replaceOnlineWord(
                    board = board,
                    bank = bank,
                    boardSize = state.boardSize,
                    path = board.wordPaths.getValue(normalized),
                )

                if (foundTargets.size == currentTargets.size) {
                    val refillTargets = selectOnlineTargetWords(
                        wordPaths = nextBoard.wordPaths,
                        avoidWords = currentTargets.toSet(),
                    )
                    if (refillTargets.size == 3) {
                        nextTargets = refillTargets
                        foundTargets.clear()
                    } else {
                        nextBoard = generateOnlineBoard(bank, state.boardSize)
                        nextTargets = selectOnlineTargetWords(nextBoard.wordPaths)
                        foundTargets.clear()
                    }
                }

                status = "Good. $rawSelection"
            } else {
                status = if (normalized in board.wordPaths) {
                    "$rawSelection not top word."
                } else {
                    "$rawSelection no good."
                }
            }

            txn.update(
                doc,
                mapOf(
                    "boardTokens" to nextBoard.cells.map { it.token },
                    "currentTargets" to nextTargets,
                    "foundTargets" to foundTargets,
                    "hostCoins" to hostCoins,
                    "guestCoins" to guestCoins,
                    "currentPlayerIndex" to nextPlayer,
                    "status" to status,
                ),
            )
        }
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { error ->
                onError(error.message ?: "Move sync failed.")
            }
    }
}

private fun com.google.firebase.firestore.DocumentSnapshot.toOnlineRoomState(): OnlineRoomState? {
    val languageName = getString("language") ?: return null
    val boardSize = getLong("boardSize")?.toInt() ?: return null
    val boardTokens = (get("boardTokens") as? List<*>)?.mapNotNull { it as? String } ?: return null
    val currentTargets = (get("currentTargets") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
    val foundTargets = (get("foundTargets") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
    return OnlineRoomState(
        code = getString("code").orEmpty(),
        matchType = getString("matchType").orEmpty(),
        hostUid = getString("hostUid").orEmpty(),
        hostName = getString("hostName").orEmpty(),
        guestUid = getString("guestUid").orEmpty(),
        guestName = getString("guestName").orEmpty(),
        language = SupportedLanguage.valueOf(languageName),
        boardSize = boardSize,
        phase = getString("phase").orEmpty(),
        boardTokens = boardTokens,
        currentTargets = currentTargets,
        foundTargets = foundTargets,
        hostCoins = getLong("hostCoins")?.toInt() ?: 0,
        guestCoins = getLong("guestCoins")?.toInt() ?: 0,
        currentPlayerIndex = getLong("currentPlayerIndex")?.toInt() ?: 0,
        status = getString("status").orEmpty(),
    )
}

private fun buildRoomPayload(
    code: String,
    hostUid: String,
    hostName: String,
    language: SupportedLanguage,
    boardSize: Int,
    boardTokens: List<String>,
    currentTargets: List<String>,
    matchType: String,
    phase: String,
    status: String,
): Map<String, Any> {
    return mapOf(
        "code" to code,
        "matchType" to matchType,
        "hostUid" to hostUid,
        "hostName" to hostName,
        "guestUid" to "",
        "guestName" to "",
        "language" to language.name,
        "boardSize" to boardSize,
        "phase" to phase,
        "boardTokens" to boardTokens,
        "currentTargets" to currentTargets,
        "foundTargets" to emptyList<String>(),
        "hostCoins" to 0,
        "guestCoins" to 0,
        "currentPlayerIndex" to 0,
        "status" to status,
    )
}

private fun joinQuickMatch(
    code: String,
    uid: String,
    username: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
) {
    val db = Firebase.firestore
    val doc = db.collection("rooms").document(code.uppercase())
    db.runTransaction { txn ->
        val snap = txn.get(doc)
        if (!snap.exists()) {
            throw IllegalStateException("Match gone.")
        }

        val hostUid = snap.getString("hostUid").orEmpty()
        val guestUid = snap.getString("guestUid").orEmpty()
        val phase = snap.getString("phase").orEmpty()
        if (hostUid == uid) {
            return@runTransaction
        }
        if (phase != "matching" || guestUid.isNotBlank()) {
            throw IllegalStateException("Match already taken.")
        }

        txn.update(
            doc,
            mapOf(
                "guestUid" to uid,
                "guestName" to username,
                "phase" to "playing",
                "status" to "Opponent found",
            ),
        )
    }
        .addOnSuccessListener { onSuccess() }
        .addOnFailureListener { error ->
            onError(error.message ?: "Could not join match.")
        }
}

private fun generateRoomCode(): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    return buildString {
        repeat(6) {
            append(alphabet[Random.nextInt(alphabet.length)])
        }
    }
}

private fun loadOnlineWordBank(
    context: Context,
    language: SupportedLanguage,
    boardSize: Int,
): OnlineWordBank {
    val rawWords = context.assets.open(language.assetPath)
        .bufferedReader()
        .useLines { lines ->
            lines.map(String::trim)
                .filter(String::isNotEmpty)
                .toList()
        }

    val tokenizedWords = rawWords
        .map(::tokenizeOnlineWord)
        .filter { it.isNotEmpty() }

    val dictionary = TrieDictionary.fromWords(
        words = rawWords,
        normalizer = language.normalizer,
    )

    val maxSeedLength = if (boardSize == 4) 5 else 6
    val seedableWords = tokenizedWords
        .filter { it.size in 3..maxSeedLength }
        .ifEmpty { tokenizedWords.filter { it.size >= 2 } }
        .ifEmpty { listOf(listOf("W", "O", "R", "D")) }

    return OnlineWordBank(
        normalizer = language.normalizer,
        seedableWords = seedableWords,
        tokenPool = seedableWords.flatten().ifEmpty { listOf("A") },
        dictionary = dictionary,
        maxWordTokens = minOf(
            tokenizedWords.maxOfOrNull(List<String>::size) ?: maxSeedLength,
            if (boardSize == 4) 6 else 8,
        ),
    )
}

private fun generateOnlineBoard(
    bank: OnlineWordBank,
    boardSize: Int,
): OnlineBoard {
    repeat(60) {
        val totalCells = boardSize * boardSize
        val tokens = MutableList(totalCells) { bank.tokenPool.random() }

        val desiredSeedCount = if (boardSize == 4) 2 else 3
        bank.seedableWords.shuffled().take(desiredSeedCount).forEach { word ->
            val path = buildOnlineSeedPath(boardSize, word.size) ?: return@forEach
            word.forEachIndexed { index, token ->
                tokens[path[index]] = token
            }
        }

        val board = onlineBoardFromTokens(tokens, boardSize, bank)
        if (selectOnlineTargetWords(board.wordPaths).size == 3) {
            return board
        }
    }

    return onlineBoardFromTokens(
        tokens = List(boardSize * boardSize) { bank.tokenPool.random() },
        boardSize = boardSize,
        bank = bank,
    )
}

private fun onlineBoardFromTokens(
    tokens: List<String>,
    boardSize: Int,
    bank: OnlineWordBank,
): OnlineBoard {
    val cells = tokens.mapIndexed { index, token ->
        OnlineCell(index = index, token = token)
    }
    return OnlineBoard(
        cells = cells,
        wordPaths = findAllOnlineWords(cells, bank, boardSize),
    )
}

private fun replaceOnlineWord(
    board: OnlineBoard,
    bank: OnlineWordBank,
    boardSize: Int,
    path: List<Int>,
): OnlineBoard {
    val nextTokens = board.cells.map { it.token }.toMutableList()
    path.forEach { index ->
        nextTokens[index] = bank.tokenPool.random()
    }
    return onlineBoardFromTokens(nextTokens, boardSize, bank)
}

private fun findAllOnlineWords(
    cells: List<OnlineCell>,
    bank: OnlineWordBank,
    boardSize: Int,
): Map<String, List<Int>> {
    val foundWords = mutableMapOf<String, List<Int>>()

    fun search(index: Int, visited: List<Int>, currentTokens: List<String>) {
        val nextTokens = currentTokens + cells[index].token
        if (nextTokens.size > bank.maxWordTokens) {
            return
        }

        val candidate = nextTokens.joinToString(separator = "")
        val normalized = bank.normalizer.normalize(candidate)
        if (normalized.isBlank() || !bank.dictionary.hasPrefix(normalized)) {
            return
        }

        if (nextTokens.size >= 3 && bank.dictionary.contains(normalized) && normalized !in foundWords) {
            foundWords[normalized] = visited
        }

        neighboringOnlineIndices(index, boardSize).forEach { next ->
            if (next !in visited) {
                search(next, visited + next, nextTokens)
            }
        }
    }

    cells.indices.forEach { index ->
        search(index, listOf(index), emptyList())
    }

    return foundWords
}

private fun selectOnlineTargetWords(
    wordPaths: Map<String, List<Int>>,
    avoidWords: Set<String> = emptySet(),
): List<String> {
    val chosen = mutableListOf<String>()
    val used = mutableSetOf<Int>()
    val preferred = wordPaths.entries.sortedWith(
        compareByDescending<Map.Entry<String, List<Int>>> { it.key.length }
            .thenBy { it.key },
    )

    preferred.forEach { (word, path) ->
        if (word in avoidWords) return@forEach
        if (path.none { it in used }) {
            chosen += word
            used += path
        }
        if (chosen.size == 3) return chosen
    }

    return chosen
}

private fun buildOnlineSeedPath(
    boardSize: Int,
    pathLength: Int,
): List<Int>? {
    val allIndices = (0 until boardSize * boardSize).shuffled()

    fun backtrack(path: List<Int>): List<Int>? {
        if (path.size == pathLength) return path
        neighboringOnlineIndices(path.last(), boardSize).shuffled().forEach { next ->
            if (next !in path) {
                val result = backtrack(path + next)
                if (result != null) return result
            }
        }
        return null
    }

    allIndices.forEach { start ->
        val result = backtrack(listOf(start))
        if (result != null) return result
    }

    return null
}

private fun neighboringOnlineIndices(
    index: Int,
    boardSize: Int,
): List<Int> {
    val row = index / boardSize
    val col = index % boardSize
    val neighbors = mutableListOf<Int>()

    for (rowOffset in -1..1) {
        for (colOffset in -1..1) {
            if (rowOffset == 0 && colOffset == 0) continue
            val nextRow = row + rowOffset
            val nextCol = col + colOffset
            if (nextRow in 0 until boardSize && nextCol in 0 until boardSize) {
                neighbors += nextRow * boardSize + nextCol
            }
        }
    }

    return neighbors
}

private fun tokenizeOnlineWord(value: String): List<String> {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return emptyList()

    val tokens = mutableListOf<String>()
    val current = StringBuilder()

    fun flush() {
        if (current.isNotEmpty()) {
            tokens += current.toString()
            current.clear()
        }
    }

    trimmed.forEach { char ->
        val joinCurrent = current.isNotEmpty() && (
            char.isOnlineCombiningMarkOrJoiner() || current.last().extendsOnlineClusterToNext()
        )
        if (!joinCurrent) flush()
        current.append(char)
    }
    flush()
    return tokens
}

private fun Char.isOnlineCombiningMarkOrJoiner(): Boolean {
    return when (Character.getType(this)) {
        Character.NON_SPACING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt() -> true
        else -> this == '\u200D' || this == '\u200C'
    }
}

private fun Char.extendsOnlineClusterToNext(): Boolean {
    return this == '\u094D' ||
        this == '\u0BCD' ||
        this == '\u0C4D' ||
        this == '\u0CCD' ||
        this == '\u200D' ||
        this == '\u200C'
}
