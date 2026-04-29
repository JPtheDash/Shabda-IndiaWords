package com.indiawords.shabda.feature.gameplay

import android.content.Context
import com.indiawords.shabda.GameMode
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.blur
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.indiawords.shabda.engine.dictionary.SupportedLanguage
import com.indiawords.shabda.engine.dictionary.TrieDictionary
import com.indiawords.shabda.engine.dictionary.WordNormalizer
import com.indiawords.shabda.engine.dictionary.WordValidator
import com.indiawords.shabda.feature.online.OnlineRoomService
import com.indiawords.shabda.feature.online.OnlineRoomState
import com.indiawords.shabda.ui.theme.IndiaWordsTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class BoardCell(
    val index: Int,
    val row: Int,
    val col: Int,
    val token: String,
)

private data class GeneratedBoard(
    val cells: List<BoardCell>,
    val seededWords: List<String>,
    val wordPaths: Map<String, List<Int>>,
) {
    val validNormalizedWords: Set<String>
        get() = wordPaths.keys
}

private data class WordBank(
    val language: SupportedLanguage,
    val displayName: String,
    val normalizer: WordNormalizer,
    val seedableWords: List<List<String>>,
    val tokenPool: List<String>,
    val dictionary: WordValidator,
    val maxWordTokens: Int,
)

private enum class WordBannerState {
    Idle,
    Dragging,
    Success,
    Failure,
}

private data class SoloLevelConfig(
    val timeLimitSeconds: Int,
    val targetTokenLengths: List<Int>,
)

private data class SoloBoardSetup(
    val board: GeneratedBoard,
    val targets: List<String>,
)

@Composable
private fun OnlineWordGameBoardRoute(
    username: String,
    fallbackOpponentName: String,
    roomCode: String,
    language: SupportedLanguage,
    boardSize: Int,
    onBack: () -> Unit,
    onGoHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val wordBank = remember(language, boardSize) {
        loadWordBank(
            context = context,
            language = language,
            boardSize = boardSize,
        )
    }
    var roomState by remember(roomCode) { mutableStateOf<OnlineRoomState?>(null) }
    var selectedWord by remember(roomCode) { mutableStateOf("") }
    var bannerWord by remember(roomCode) { mutableStateOf("") }
    var bannerState by remember(roomCode) { mutableStateOf(WordBannerState.Idle) }
    var bannerToken by remember(roomCode) { mutableIntStateOf(0) }
    var highlightedPath by remember(roomCode) { mutableStateOf<List<Int>>(emptyList()) }
    var isResolvingWord by remember(roomCode) { mutableStateOf(false) }
    val selectedPath = remember(roomCode) { mutableStateListOf<Int>() }

    fun clearSelection() {
        selectedPath.clear()
        selectedWord = ""
    }

    fun showBanner(
        word: String,
        state: WordBannerState,
        autoClearDelayMillis: Long? = null,
    ) {
        bannerToken += 1
        val currentToken = bannerToken
        bannerWord = word
        bannerState = state
        if (autoClearDelayMillis != null) {
            coroutineScope.launch {
                delay(autoClearDelayMillis)
                if (bannerToken == currentToken) {
                    bannerWord = ""
                    bannerState = WordBannerState.Idle
                }
            }
        }
    }

    DisposableEffect(roomCode) {
        val registration = OnlineRoomService.observeRoom(
            code = roomCode,
            onUpdate = { state ->
                roomState = state
                isResolvingWord = false
                highlightedPath = emptyList()
            },
            onError = {},
        )
        onDispose { registration.remove() }
    }

    val state = roomState
    if (state == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
        ) {
            Text("Joining room...")
        }
        return
    }

    val board = remember(state.boardTokens) {
        buildBoardFromTokens(
            tokens = state.boardTokens,
            wordBank = wordBank,
            boardSize = state.boardSize,
        )
    }
    val localPlayerIndex = if (state.hostName == username) 0 else 1
    val opponentName = if (localPlayerIndex == 0) {
        state.guestName.ifBlank { fallbackOpponentName }
    } else {
        state.hostName.ifBlank { fallbackOpponentName }
    }

    WordGameBoardScreen(
        username = username,
        opponentName = opponentName,
        gameMode = GameMode.VS,
        languageLabel = wordBank.displayName,
        boardSize = state.boardSize,
        currentPlayerIndex = state.currentPlayerIndex,
        playerOneCoins = state.hostCoins,
        playerTwoCoins = state.guestCoins,
        wordsFound = 0,
        status = state.status,
        bannerWord = bannerWord,
        bannerState = bannerState,
        currentTargets = state.currentTargets,
        foundTargets = state.foundTargets,
        selectedPath = selectedPath,
        highlightedPath = highlightedPath,
        failedPath = emptyList(),
        isResolvingWord = isResolvingWord,
        board = board,
        onPathChanged = { path ->
            if (state.currentPlayerIndex != localPlayerIndex || isResolvingWord) {
                return@WordGameBoardScreen
            }
            selectedPath.clear()
            selectedPath.addAll(path)
            selectedWord = path.joinToString(separator = "") { index -> board.cells[index].token }
            bannerWord = selectedWord
            bannerState = if (selectedWord.isBlank()) WordBannerState.Idle else WordBannerState.Dragging
        },
        onPathCompleted = { path ->
            if (state.currentPlayerIndex != localPlayerIndex || isResolvingWord) {
                clearSelection()
                return@WordGameBoardScreen
            }
            val rawSelection = path.joinToString(separator = "") { index -> board.cells[index].token }
            val normalizedSelection = wordBank.normalizer.normalize(rawSelection)
            if (path.size < 2 || normalizedSelection.isBlank()) {
                clearSelection()
                bannerWord = ""
                bannerState = WordBannerState.Idle
                return@WordGameBoardScreen
            }

            if (normalizedSelection in state.currentTargets &&
                normalizedSelection !in state.foundTargets &&
                normalizedSelection in board.validNormalizedWords
            ) {
                highlightedPath = path.toList()
                isResolvingWord = true
                showBanner(rawSelection, WordBannerState.Success, 800)
            } else {
                showBanner(rawSelection, WordBannerState.Failure, 900)
            }

            OnlineRoomService.submitMove(
                context = context,
                code = roomCode,
                rawSelection = rawSelection,
                onSuccess = {
                    clearSelection()
                },
                onError = {
                    clearSelection()
                },
            )
        },
        onShuffle = {},
        onBack = onBack,
        onGoHome = onGoHome,
        modifier = modifier,
    )
}

@Composable
fun WordGameBoardRoute(
    username: String,
    opponentName: String,
    gameMode: GameMode,
    onlineRoomCode: String? = null,
    language: SupportedLanguage,
    boardSize: Int,
    selectedLevel: Int = 1,
    onLevelUnlocked: (Int) -> Unit = {},
    onBack: () -> Unit,
    onGoHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (onlineRoomCode != null) {
        OnlineWordGameBoardRoute(
            username = username,
            fallbackOpponentName = opponentName,
            roomCode = onlineRoomCode,
            language = language,
            boardSize = boardSize,
            onBack = onBack,
            onGoHome = onGoHome,
            modifier = modifier,
        )
        return
    }

    val context = LocalContext.current
    val wordBank = remember(language, boardSize) {
        loadWordBank(
            context = context,
            language = language,
            boardSize = boardSize,
        )
    }
    val initialLevelConfig = remember(selectedLevel) {
        soloLevelConfig(selectedLevel)
    }
    val initialSetup = remember(language, boardSize, selectedLevel) {
        prepareSoloBoardSetup(
            wordBank = wordBank,
            boardSize = boardSize,
            desiredTokenLengths = initialLevelConfig.targetTokenLengths.take(3),
        )
    }

    var board by remember(language, boardSize) {
        mutableStateOf(initialSetup.board)
    }
    var playerOneCoins by remember(language, boardSize, gameMode) { mutableIntStateOf(0) }
    var playerTwoCoins by remember(language, boardSize, gameMode) { mutableIntStateOf(0) }
    var currentPlayerIndex by remember(language, boardSize, gameMode) { mutableIntStateOf(0) }
    var wordsFound by remember(language, boardSize) { mutableIntStateOf(0) }
    var currentLevel by remember(language, boardSize, gameMode, selectedLevel) {
        mutableIntStateOf(selectedLevel)
    }
    var remainingSeconds by remember(language, boardSize, gameMode, selectedLevel) {
        mutableIntStateOf(initialLevelConfig.timeLimitSeconds)
    }
    var levelStars by remember(language, boardSize, gameMode, selectedLevel) {
        mutableIntStateOf(0)
    }
    var timerCycle by remember(language, boardSize, gameMode, selectedLevel) {
        mutableIntStateOf(0)
    }
    var selectedWord by remember(language, boardSize) { mutableStateOf("") }
    var status by remember(language, boardSize, gameMode, username, opponentName) {
        mutableStateOf(
            if (gameMode == GameMode.VS) {
                "${username.ifBlank { "Player 1" }} turn."
            } else {
                "Trace words."
            },
        )
    }
    var bannerWord by remember(language, boardSize) { mutableStateOf("") }
    var bannerState by remember(language, boardSize) { mutableStateOf(WordBannerState.Idle) }
    var bannerToken by remember(language, boardSize) { mutableIntStateOf(0) }
    var highlightedPath by remember(language, boardSize) { mutableStateOf<List<Int>>(emptyList()) }
    var failedPath by remember(language, boardSize) { mutableStateOf<List<Int>>(emptyList()) }
    var isResolvingWord by remember(language, boardSize) { mutableStateOf(false) }
    var currentTargets by remember(language, boardSize) {
        mutableStateOf(initialSetup.targets)
    }
    val foundTargets = remember(language, boardSize) { mutableStateListOf<String>() }
    val completedLevelWords = remember(language, boardSize, gameMode, selectedLevel) {
        mutableStateListOf<String>()
    }
    val selectedPath = remember(language, boardSize) { mutableStateListOf<Int>() }
    val coroutineScope = rememberCoroutineScope()
    val levelConfig = remember(currentLevel) { soloLevelConfig(currentLevel) }
    val totalWordsPerLevel = levelConfig.targetTokenLengths.size

    fun nextBatchLengths(level: Int, wordsSolved: Int): List<Int> {
        return soloLevelConfig(level).targetTokenLengths
            .drop(wordsSolved)
            .take(3)
    }

    fun selectTargetsForProgress(
        boardState: GeneratedBoard,
        level: Int,
        wordsSolved: Int,
        avoidWords: Set<String>,
    ): List<String> {
        return selectTargetWords(
            wordPaths = boardState.wordPaths,
            desiredTokenLengths = nextBatchLengths(level, wordsSolved),
            avoidWords = avoidWords,
        )
    }

    fun freshSetupForProgress(
        level: Int,
        wordsSolved: Int,
        avoidWords: Set<String>,
    ): SoloBoardSetup {
        return prepareSoloBoardSetup(
            wordBank = wordBank,
            boardSize = boardSize,
            desiredTokenLengths = nextBatchLengths(level, wordsSolved),
            avoidWords = avoidWords,
        )
    }

    fun updateSelectedWord(path: List<Int>) {
        selectedWord = path.joinToString(separator = "") { index ->
            board.cells[index].token
        }
    }

    fun clearSelection() {
        selectedPath.clear()
        selectedWord = ""
    }

    fun showBanner(
        word: String,
        state: WordBannerState,
        autoClearDelayMillis: Long? = null,
    ) {
        bannerToken += 1
        val currentToken = bannerToken
        bannerWord = word
        bannerState = state

        if (autoClearDelayMillis != null) {
            coroutineScope.launch {
                delay(autoClearDelayMillis)
                if (bannerToken == currentToken) {
                    bannerState = WordBannerState.Idle
                    bannerWord = ""
                }
            }
        }
    }

    LaunchedEffect(gameMode, currentLevel, timerCycle) {
        if (gameMode != GameMode.SOLO) {
            return@LaunchedEffect
        }
        while (remainingSeconds > 0 && wordsFound < totalWordsPerLevel) {
            delay(1000)
            if (!isResolvingWord) {
                remainingSeconds -= 1
            }
        }
        if (remainingSeconds <= 0 && wordsFound < totalWordsPerLevel) {
            showBanner("Time Up", WordBannerState.Failure, 1200)
            highlightedPath = emptyList()
            failedPath = emptyList()
            clearSelection()
            val retrySetup = freshSetupForProgress(
                level = currentLevel,
                wordsSolved = 0,
                avoidWords = emptySet(),
            )
            board = retrySetup.board
            currentTargets = retrySetup.targets
            foundTargets.clear()
            completedLevelWords.clear()
            wordsFound = 0
            remainingSeconds = soloLevelConfig(currentLevel).timeLimitSeconds
            timerCycle += 1
            status = "Retry L$currentLevel."
        }
    }

    fun resetBoard(message: String) {
        val resetSetup = freshSetupForProgress(
            level = selectedLevel,
            wordsSolved = 0,
            avoidWords = emptySet(),
        )
        board = resetSetup.board
        currentTargets = resetSetup.targets
        foundTargets.clear()
        completedLevelWords.clear()
        highlightedPath = emptyList()
        failedPath = emptyList()
        isResolvingWord = false
        currentPlayerIndex = 0
        playerOneCoins = 0
        playerTwoCoins = 0
        wordsFound = 0
        currentLevel = selectedLevel
        remainingSeconds = initialLevelConfig.timeLimitSeconds
        levelStars = 0
        timerCycle += 1
        clearSelection()
        bannerWord = ""
        bannerState = WordBannerState.Idle
        status = message
    }

    WordGameBoardScreen(
        username = username,
        opponentName = opponentName,
        gameMode = gameMode,
        languageLabel = wordBank.displayName,
        boardSize = boardSize,
        currentPlayerIndex = currentPlayerIndex,
        playerOneCoins = playerOneCoins,
        playerTwoCoins = playerTwoCoins,
        wordsFound = wordsFound,
        currentLevel = currentLevel,
        totalWordsPerLevel = totalWordsPerLevel,
        remainingSeconds = remainingSeconds,
        levelStars = levelStars,
        status = status,
        bannerWord = bannerWord,
        bannerState = bannerState,
        currentTargets = currentTargets,
        foundTargets = foundTargets,
        selectedPath = selectedPath,
        highlightedPath = highlightedPath,
        failedPath = failedPath,
        isResolvingWord = isResolvingWord,
        board = board,
        onPathChanged = { path ->
            if (isResolvingWord) {
                return@WordGameBoardScreen
            }
            selectedPath.clear()
            selectedPath.addAll(path)
            updateSelectedWord(path)
            bannerWord = selectedWord
            bannerState = if (selectedWord.isBlank()) {
                WordBannerState.Idle
            } else {
                WordBannerState.Dragging
            }
        },
        onPathCompleted = { path ->
            if (isResolvingWord) {
                return@WordGameBoardScreen
            }
            val rawSelection = path.joinToString(separator = "") { index -> board.cells[index].token }
            val normalizedSelection = wordBank.normalizer.normalize(
                rawSelection,
            )

            if (path.size < 2 || normalizedSelection.isBlank()) {
                highlightedPath = emptyList()
                failedPath = emptyList()
                clearSelection()
                status = "Swipe top words."
                bannerWord = ""
                bannerState = WordBannerState.Idle
                return@WordGameBoardScreen
            }

            if (normalizedSelection in currentTargets && normalizedSelection !in foundTargets) {
                val resolvedPath = path.toList()
                val earnedCoins = normalizedSelection.length * 10
                if (gameMode == GameMode.VS) {
                    if (currentPlayerIndex == 0) {
                        playerOneCoins += earnedCoins
                    } else {
                        playerTwoCoins += earnedCoins
                    }
                } else {
                    playerOneCoins += earnedCoins
                }
                wordsFound += 1
                isResolvingWord = true
                highlightedPath = resolvedPath
                failedPath = emptyList()
                selectedPath.clear()
                selectedPath.addAll(resolvedPath)
                foundTargets += normalizedSelection
                completedLevelWords += normalizedSelection
                status = rawSelection
                showBanner(
                    word = rawSelection,
                    state = WordBannerState.Success,
                    autoClearDelayMillis = 900,
                )
                coroutineScope.launch {
                    delay(500)
                    board = replaceFoundWord(
                        board = board,
                        wordBank = wordBank,
                        boardSize = boardSize,
                        path = resolvedPath,
                    )
                    highlightedPath = emptyList()
                    failedPath = emptyList()
                    isResolvingWord = false
                    clearSelection()
                    if (gameMode == GameMode.VS) {
                        currentPlayerIndex = 1 - currentPlayerIndex
                    }

                    if (gameMode == GameMode.SOLO && wordsFound >= totalWordsPerLevel) {
                        levelStars = when {
                            remainingSeconds >= 100 -> 3
                            remainingSeconds >= 50 -> 2
                            else -> 1
                        }
                        status = "L$currentLevel clear"
                        showBanner(
                            word = "L$currentLevel ${"★".repeat(levelStars)}",
                            state = WordBannerState.Success,
                            autoClearDelayMillis = 1200,
                        )
                        delay(900)
                        currentLevel += 1
                        onLevelUnlocked(currentLevel)
                        val nextLevelSetup = freshSetupForProgress(
                            level = currentLevel,
                            wordsSolved = 0,
                            avoidWords = emptySet(),
                        )
                        remainingSeconds = soloLevelConfig(currentLevel).timeLimitSeconds
                        wordsFound = 0
                        timerCycle += 1
                        board = nextLevelSetup.board
                        currentTargets = nextLevelSetup.targets
                        foundTargets.clear()
                        completedLevelWords.clear()
                        status = "L$currentLevel"
                        return@launch
                    }

                    if (foundTargets.size == currentTargets.size) {
                        val nextTargets = selectTargetsForProgress(
                            boardState = board,
                            level = currentLevel,
                            wordsSolved = wordsFound,
                            avoidWords = completedLevelWords.toSet(),
                        )
                        if (nextTargets.size == nextBatchLengths(currentLevel, wordsFound).size) {
                            currentTargets = nextTargets
                            foundTargets.clear()
                            status = if (gameMode == GameMode.VS) {
                                "${if (currentPlayerIndex == 0) username else opponentName} turn."
                            } else {
                                "Next set."
                            }
                        } else {
                            val nextSetup = freshSetupForProgress(
                                level = currentLevel,
                                wordsSolved = wordsFound,
                                avoidWords = completedLevelWords.toSet(),
                            )
                            board = nextSetup.board
                            currentTargets = nextSetup.targets
                            foundTargets.clear()
                            status = if (gameMode == GameMode.VS) {
                                "${if (currentPlayerIndex == 0) username else opponentName} turn."
                            } else {
                                "Fresh set."
                            }
                        }
                    } else {
                        status = if (gameMode == GameMode.VS) {
                            "${if (currentPlayerIndex == 0) username else opponentName} turn."
                        } else {
                            "${totalWordsPerLevel - wordsFound} left."
                        }
                    }
                }
            } else {
                highlightedPath = emptyList()
                failedPath = path.toList()
                if (gameMode == GameMode.VS) {
                    currentPlayerIndex = 1 - currentPlayerIndex
                }
                status = if (normalizedSelection in board.validNormalizedWords) {
                    if (gameMode == GameMode.VS) {
                        "${if (currentPlayerIndex == 0) username else opponentName} turn."
                    } else {
                        "Not in set."
                    }
                } else {
                    if (gameMode == GameMode.VS) {
                        "${if (currentPlayerIndex == 0) username else opponentName} turn."
                    } else {
                        "No match."
                    }
                }
                showBanner(
                    word = rawSelection,
                    state = WordBannerState.Failure,
                    autoClearDelayMillis = 1100,
                )
                coroutineScope.launch {
                    delay(280)
                    failedPath = emptyList()
                }
                clearSelection()
            }
        },
        onShuffle = {
            resetBoard("Fresh set.")
        },
        onAddTime = {
            if (gameMode != GameMode.SOLO) {
                return@WordGameBoardScreen
            }
            if (playerOneCoins >= 500) {
                playerOneCoins -= 500
                remainingSeconds += 10
                status = "+10s bought."
                showBanner("Plus 10s", WordBannerState.Success, 900)
            } else {
                status = "Need 500 coins."
                showBanner("Need 500", WordBannerState.Failure, 900)
            }
        },
        onHint = {
            if (gameMode != GameMode.SOLO) {
                return@WordGameBoardScreen
            }
            val hintWord = currentTargets.firstOrNull { it !in foundTargets && it in board.wordPaths }
            val hintPath = hintWord?.let(board.wordPaths::get)
            if (hintWord != null && hintPath != null) {
                highlightedPath = hintPath
                showBanner("Hint: $hintWord", WordBannerState.Dragging, 1400)
                coroutineScope.launch {
                    delay(1400)
                    if (!isResolvingWord) {
                        highlightedPath = emptyList()
                    }
                }
            } else {
                showBanner("No hint", WordBannerState.Failure, 900)
            }
        },
        onBack = onBack,
        onGoHome = onGoHome,
        modifier = modifier,
    )
}

@Composable
private fun WordGameBoardScreen(
    username: String,
    opponentName: String,
    gameMode: GameMode,
    languageLabel: String,
    boardSize: Int,
    currentPlayerIndex: Int,
    playerOneCoins: Int,
    playerTwoCoins: Int,
    wordsFound: Int,
    currentLevel: Int = 1,
    totalWordsPerLevel: Int = 9,
    remainingSeconds: Int = 150,
    levelStars: Int = 0,
    status: String,
    bannerWord: String,
    bannerState: WordBannerState,
    currentTargets: List<String>,
    foundTargets: List<String>,
    selectedPath: List<Int>,
    highlightedPath: List<Int>,
    failedPath: List<Int>,
    isResolvingWord: Boolean,
    board: GeneratedBoard,
    onPathChanged: (List<Int>) -> Unit,
    onPathCompleted: (List<Int>) -> Unit,
    onShuffle: () -> Unit,
    onAddTime: () -> Unit = {},
    onHint: () -> Unit = {},
    onBack: () -> Unit,
    onGoHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animatedPlayerOneCoins by animateIntAsState(
        targetValue = playerOneCoins,
        animationSpec = tween(durationMillis = 380),
        label = "player-one-coins",
    )
    val animatedPlayerTwoCoins by animateIntAsState(
        targetValue = playerTwoCoins,
        animationSpec = tween(durationMillis = 380),
        label = "player-two-coins",
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    listOf(
                        Color(0xFF0F1115),
                        Color(0xFF161A22),
                        Color(0xFF1B1F2A),
                    ),
                ),
            )
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(220.dp)
                .blur(64.dp)
                .background(
                    brush = Brush.radialGradient(
                        listOf(
                            Color(0x445C6BC0),
                            Color.Transparent,
                        ),
                    ),
                    shape = RoundedCornerShape(999.dp),
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(180.dp)
                .blur(56.dp)
                .background(
                    brush = Brush.radialGradient(
                        listOf(
                            Color(0x22FFD54F),
                            Color.Transparent,
                        ),
                    ),
                    shape = RoundedCornerShape(999.dp),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (gameMode == GameMode.VS) {
                    PlayerScoreCard(
                        name = username,
                        score = animatedPlayerOneCoins,
                        active = currentPlayerIndex == 0,
                        modifier = Modifier.weight(1f),
                    )
                    PlayerScoreCard(
                        name = opponentName,
                        score = animatedPlayerTwoCoins,
                        active = currentPlayerIndex == 1,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0x14FFFFFF),
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                width = 1.dp,
                                color = Color(0x22FFFFFF),
                                shape = RoundedCornerShape(24.dp),
                            ),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Surface(
                                color = Color(0x1FFFD54F),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = username.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color(0xFFFFF4D1),
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = username,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFFF7F8FB),
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "$languageLabel • ${boardSize}x$boardSize",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFA6AEBD),
                                )
                            }
                        }
                    }

                    PremiumCoinPill(coins = animatedPlayerOneCoins)
                }
            }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            PremiumPillButton(
                label = "Shuffle",
                icon = Icons.Rounded.Casino,
                onClick = onShuffle,
                modifier = Modifier.weight(1f),
            )
            PremiumPillButton(
                label = "Levels",
                icon = Icons.Rounded.Layers,
                onClick = onBack,
                modifier = Modifier.weight(1f),
            )
            PremiumPillButton(
                label = "Exit",
                icon = Icons.Rounded.Home,
                onClick = onGoHome,
                accent = false,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            color = Color(0x12FFFFFF),
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = Color(0x18FFFFFF),
                    shape = RoundedCornerShape(26.dp),
                ),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                if (gameMode == GameMode.SOLO) {
                    SoloLevelHud(
                        level = currentLevel,
                        wordsFound = wordsFound,
                        totalWords = totalWordsPerLevel,
                        remainingSeconds = remainingSeconds,
                        stars = levelStars,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                } else {
                    Text(
                        text = "${if (currentPlayerIndex == 0) username else opponentName} turn",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFF5F7FD),
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Targets",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFF5F7FD),
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "$wordsFound / $totalWordsPerLevel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFA6AEBD),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                TargetWordsStrip(
                    words = currentTargets,
                    foundWords = foundTargets.toSet(),
                )

                if (gameMode == GameMode.SOLO) {
                    Spacer(modifier = Modifier.height(12.dp))
                    SoloBoostRow(
                        canAddTime = playerOneCoins >= 500,
                        onAddTime = onAddTime,
                        onHint = onHint,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        WordBanner(
            word = bannerWord,
            state = bannerState,
            fallbackText = status,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            shape = RoundedCornerShape(30.dp),
            color = Color(0x10FFFFFF),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(
                    width = 1.dp,
                    color = Color(0x18FFFFFF),
                    shape = RoundedCornerShape(30.dp),
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
            ) {
                PlayableBoard(
                    board = board,
                    boardSize = boardSize,
                    selectedPath = selectedPath,
                    highlightedPath = highlightedPath,
                    failedPath = failedPath,
                    interactionEnabled = !isResolvingWord,
                    onPathChanged = onPathChanged,
                    onPathCompleted = onPathCompleted,
                )
            }
        }
    }
}
}

@Composable
private fun PremiumCoinPill(coins: Int) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0x145C6BC0),
        modifier = Modifier.border(
            width = 1.dp,
            color = Color(0x335C6BC0),
            shape = RoundedCornerShape(22.dp),
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
        ) {
            Surface(
                color = Color(0x18FFD54F),
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    text = "C",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFFFE18D),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                )
            }
            Text(
                text = coins.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFFF5F7FD),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun SoloLevelHud(
    level: Int,
    wordsFound: Int,
    totalWords: Int,
    remainingSeconds: Int,
    stars: Int,
) {
    val timerDanger = remainingSeconds <= 20
    val timerScale by animateFloatAsState(
        targetValue = if (timerDanger) 1.05f else 1f,
        animationSpec = tween(durationMillis = 500),
        label = "timer-scale",
    )
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0x102A2F3A),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Column {
                Text(
                    text = "L$level",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color(0xFFF7F8FB),
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "$wordsFound of $totalWords words",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFA6AEBD),
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = "${remainingSeconds}s",
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (timerDanger) Color(0xFFFFD54F) else Color(0xFFB7C0FF),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.graphicsLayer {
                        scaleX = timerScale
                        scaleY = timerScale
                    },
                )
                Text(
                    text = if (stars > 0) "${"★".repeat(stars)}" else "No stars yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFA6AEBD),
                )
            }
        }
    }
}

@Composable
private fun SoloBoostRow(
    canAddTime: Boolean,
    onAddTime: () -> Unit,
    onHint: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        PremiumPillButton(
            label = "+10s",
            icon = Icons.Rounded.AutoAwesome,
            enabled = canAddTime,
            onClick = onAddTime,
            modifier = Modifier.weight(1f),
        )
        PremiumPillButton(
            label = "Hint",
            icon = Icons.Rounded.AutoAwesome,
            onClick = onHint,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PlayerScoreCard(
    name: String,
    score: Int,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (active) Color(0x165C6BC0) else Color(0x12FFFFFF),
        modifier = modifier.border(
            width = 1.dp,
            color = if (active) Color(0x665C6BC0) else Color(0x18FFFFFF),
            shape = RoundedCornerShape(22.dp),
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFFF5F7FD),
                maxLines = 1,
            )
            Text(
                text = "$score coins",
                style = MaterialTheme.typography.bodyLarge,
                color = if (active) Color(0xFFFFD54F) else Color(0xFFA6AEBD),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun TargetWordsStrip(
    words: List<String>,
    foundWords: Set<String>,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        words.forEach { word ->
            val found = word in foundWords
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (found) Color(0x1427D17F) else Color(0x10FFFFFF),
                modifier = Modifier
                    .weight(1f)
                    .border(
                        width = 1.dp,
                        color = if (found) Color(0x6627D17F) else Color(0x18FFFFFF),
                        shape = RoundedCornerShape(18.dp),
                    ),
            ) {
                Text(
                    text = word,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (found) Color(0xFFBDF4D7) else Color(0xFFF5F7FD),
                    textDecoration = if (found) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun WordBanner(
    word: String,
    state: WordBannerState,
    fallbackText: String,
) {
    val visibleWord = word.isNotBlank()
    val alpha by animateFloatAsState(
        targetValue = when {
            !visibleWord -> 1f
            state == WordBannerState.Failure -> 0f
            else -> 1f
        },
        animationSpec = tween(
            durationMillis = if (state == WordBannerState.Failure) 900 else 220,
        ),
        label = "word-banner-alpha",
    )
    val translationY by animateFloatAsState(
        targetValue = if (state == WordBannerState.Failure) -14f else 0f,
        animationSpec = tween(durationMillis = 900),
        label = "word-banner-y",
    )

    val backgroundColor = when (state) {
        WordBannerState.Success -> Color(0x165C6BC0)
        WordBannerState.Failure -> Color(0x22D96B6B)
        WordBannerState.Dragging -> Color(0xFF151B2A)
        WordBannerState.Idle -> Color(0xFF151B2A)
    }
    val borderColor = when (state) {
        WordBannerState.Success -> Color(0x665C6BC0)
        WordBannerState.Failure -> Color(0x66D96B6B)
        WordBannerState.Dragging -> Color(0x225C6BC0)
        WordBannerState.Idle -> Color(0x225C6BC0)
    }
    val textColor = when (state) {
        WordBannerState.Success -> Color(0xFFE6EAFE)
        WordBannerState.Failure -> Color(0xFFFFC5C5)
        WordBannerState.Dragging -> Color(0xFFF5F7FD)
        WordBannerState.Idle -> Color(0xFFBAC2D4)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = backgroundColor,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = IndiaWordsTheme.spacing.borderThin,
                color = borderColor,
                shape = RoundedCornerShape(24.dp),
            )
            .graphicsLayer {
                this.alpha = alpha
                this.translationY = translationY
            },
    ) {
        Text(
            text = if (visibleWord) word else fallbackText,
            style = MaterialTheme.typography.titleMedium,
            color = textColor,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
        )
    }
}

@Composable
private fun PremiumPillButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    accent: Boolean = true,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (accent) Color(0xFF232A3A) else Color(0xFF171C28),
            contentColor = if (accent) Color(0xFFF5F7FD) else Color(0xFFAEB6C8),
            disabledContainerColor = Color(0xFF171C28),
            disabledContentColor = Color(0xFF5E687C),
        ),
        modifier = modifier
            .height(42.dp)
            .graphicsLayer {
                scaleX = if (pressed) 0.96f else 1f
                scaleY = if (pressed) 0.96f else 1f
            },
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (accent) Color(0xFFFFD54F) else Color(0xFF8C96A8),
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun PlayableBoard(
    board: GeneratedBoard,
    boardSize: Int,
    selectedPath: List<Int>,
    highlightedPath: List<Int>,
    failedPath: List<Int>,
    interactionEnabled: Boolean,
    onPathChanged: (List<Int>) -> Unit,
    onPathCompleted: (List<Int>) -> Unit,
) {
    var dragPointer by remember(board.cells, boardSize, interactionEnabled) { mutableStateOf<Offset?>(null) }

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
    ) {
        val boardGap = 10.dp
        val tileSize = min(
            82.dp,
            (maxWidth - (boardGap * (boardSize - 1))) / boardSize,
        )

        val tileSizePx = with(androidx.compose.ui.platform.LocalDensity.current) { tileSize.toPx() }
        val gapPx = with(androidx.compose.ui.platform.LocalDensity.current) { boardGap.toPx() }
        val hitPaddingPx = gapPx * 0.16f

        val boardModifier = Modifier
            .align(Alignment.Center)
            .size(tileSize * boardSize + boardGap * (boardSize - 1))
            .aspectRatio(1f)
            .then(
                if (interactionEnabled) {
                    Modifier.pointerInput(board.cells, boardSize) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var currentPath = emptyList<Int>()

                        findCellIndexAtOffset(
                            offset = down.position,
                            boardSize = boardSize,
                            tileSizePx = tileSizePx,
                            gapPx = gapPx,
                            hitPaddingPx = hitPaddingPx,
                        )?.let { index ->
                            currentPath = listOf(index)
                            dragPointer = down.position
                            onPathChanged(currentPath)
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: continue
                            dragPointer = change.position

                            findCellIndexAtOffset(
                                offset = change.position,
                                boardSize = boardSize,
                                tileSizePx = tileSizePx,
                                gapPx = gapPx,
                                hitPaddingPx = hitPaddingPx,
                            )?.let { index ->
                                val nextPath = updatePath(
                                    currentPath = currentPath,
                                    candidate = index,
                                    boardSize = boardSize,
                                )
                                if (nextPath != currentPath) {
                                    currentPath = nextPath
                                    onPathChanged(currentPath)
                                }
                            }

                            if (event.changes.none { it.pressed }) {
                                break
                            }
                        }

                        onPathCompleted(currentPath)
                        dragPointer = null
                    }
                    }
                } else {
                    Modifier
                },
            )

        Box(
            modifier = boardModifier,
        ) {
            Canvas(
                modifier = Modifier.matchParentSize(),
            ) {
                val linePath = if (highlightedPath.isNotEmpty()) highlightedPath else selectedPath
                val selectedCenters = linePath.map { index ->
                    centerForCellIndex(
                        index = index,
                        boardSize = boardSize,
                        tileSizePx = tileSizePx,
                        gapPx = gapPx,
                    )
                }

                selectedCenters.zipWithNext().forEach { (start, end) ->
                    drawLine(
                        color = Color(0x445C6BC0),
                        start = start,
                        end = end,
                        strokeWidth = 16f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color(0xFFFFD54F),
                        start = start,
                        end = end,
                        strokeWidth = 8f,
                        cap = StrokeCap.Round,
                    )
                }

                if (selectedCenters.isNotEmpty() && dragPointer != null) {
                    val start = selectedCenters.last()
                    val end = dragPointer ?: start
                    drawLine(
                        color = Color(0x335C6BC0),
                        start = start,
                        end = end,
                        strokeWidth = 12f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color(0xFFFFD54F),
                        start = start,
                        end = end,
                        strokeWidth = 6f,
                        cap = StrokeCap.Round,
                    )
                    drawArrowHead(
                        start = start,
                        end = end,
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(boardGap),
            ) {
                repeat(boardSize) { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(boardGap),
                    ) {
                        repeat(boardSize) { col ->
                            val index = row * boardSize + col
                            val cell = board.cells[index]
                            val isHighlightedTile = index in highlightedPath
                            val isSelectedTile = index in selectedPath || isHighlightedTile
                            val isFailedTile = index in failedPath
                            BoardTile(
                                token = cell.token,
                                selected = isSelectedTile,
                                highlighted = isHighlightedTile,
                                failed = isFailedTile,
                                tileSize = tileSize,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardTile(
    token: String,
    selected: Boolean,
    highlighted: Boolean,
    failed: Boolean,
    tileSize: Dp,
) {
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(failed) {
        if (failed) {
            shakeOffset.snapTo(0f)
            shakeOffset.animateTo(-10f, tween(45))
            shakeOffset.animateTo(10f, tween(65))
            shakeOffset.animateTo(-7f, tween(55))
            shakeOffset.animateTo(7f, tween(45))
            shakeOffset.animateTo(0f, tween(40))
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (highlighted) 0.96f else 1f,
        animationSpec = tween(durationMillis = 180),
        label = "tile-alpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (highlighted || selected) 1.04f else 1f,
        animationSpec = tween(durationMillis = 180),
        label = "tile-scale",
    )

    val brush = if (highlighted) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF53E08C),
                Color(0xFF1F9D5A),
            ),
        )
    } else if (selected) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF7D8DF2),
                Color(0xFF5666C9),
            ),
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xFF35415B),
                Color(0xFF222A3D),
            ),
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        modifier = Modifier
            .size(tileSize)
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
                shadowElevation = if (selected || highlighted) 20f else 10f
                translationX = shakeOffset.value
            }
            .border(
                width = 1.dp,
                color = when {
                    highlighted -> Color(0xAA53E08C)
                    failed -> Color(0xAADB5B74)
                    selected -> Color(0xAAFFD54F)
                    else -> Color(0x225C6BC0)
                },
                shape = RoundedCornerShape(16.dp),
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(brush, shape = RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0x22FFFFFF),
                                Color.Transparent,
                            ),
                        ),
                        shape = RoundedCornerShape(16.dp),
                    ),
            )
            Text(
                text = token,
                color = Color(0xFFF8FAFF),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                lineHeight = 24.sp,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

private fun updatePath(
    currentPath: List<Int>,
    candidate: Int,
    boardSize: Int,
): List<Int> {
    if (currentPath.isEmpty()) {
        return listOf(candidate)
    }

    val last = currentPath.last()
    if (candidate == last) {
        return currentPath
    }

    if (currentPath.size > 1 && candidate == currentPath[currentPath.lastIndex - 1]) {
        return currentPath.dropLast(1)
    }

    if (candidate in currentPath) {
        return currentPath
    }

    return if (areAdjacent(last, candidate, boardSize)) {
        currentPath + candidate
    } else {
        currentPath
    }
}

private fun areAdjacent(
    first: Int,
    second: Int,
    boardSize: Int,
): Boolean {
    val firstRow = first / boardSize
    val firstCol = first % boardSize
    val secondRow = second / boardSize
    val secondCol = second % boardSize
    return kotlin.math.abs(firstRow - secondRow) <= 1 &&
        kotlin.math.abs(firstCol - secondCol) <= 1
}

private fun findCellIndexAtOffset(
    offset: Offset,
    boardSize: Int,
    tileSizePx: Float,
    gapPx: Float,
    hitPaddingPx: Float,
): Int? {
    repeat(boardSize) { row ->
        repeat(boardSize) { col ->
            val left = col * (tileSizePx + gapPx) - hitPaddingPx
            val top = row * (tileSizePx + gapPx) - hitPaddingPx
            val right = left + tileSizePx + (hitPaddingPx * 2)
            val bottom = top + tileSizePx + (hitPaddingPx * 2)
            if (offset.x in left..right && offset.y in top..bottom) {
                return row * boardSize + col
            }
        }
    }
    return null
}

private fun centerForCellIndex(
    index: Int,
    boardSize: Int,
    tileSizePx: Float,
    gapPx: Float,
): Offset {
    val row = index / boardSize
    val col = index % boardSize
    return Offset(
        x = col * (tileSizePx + gapPx) + (tileSizePx / 2f),
        y = row * (tileSizePx + gapPx) + (tileSizePx / 2f),
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawArrowHead(
    start: Offset,
    end: Offset,
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val distance = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
    if (distance < 12f) {
        return
    }

    val unitX = dx / distance
    val unitY = dy / distance
    val baseX = end.x - (unitX * 18f)
    val baseY = end.y - (unitY * 18f)
    val perpX = -unitY
    val perpY = unitX

    drawLine(
        color = Color(0xFFFFD54F),
        start = end,
        end = Offset(baseX + (perpX * 8f), baseY + (perpY * 8f)),
        strokeWidth = 6f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = Color(0xFFFFD54F),
        start = end,
        end = Offset(baseX - (perpX * 8f), baseY - (perpY * 8f)),
        strokeWidth = 6f,
        cap = StrokeCap.Round,
    )
}

private fun loadWordBank(
    context: Context,
    language: SupportedLanguage,
    boardSize: Int,
): WordBank {
    val rawWords = context.assets.open(language.assetPath)
        .bufferedReader()
        .useLines { lines ->
            lines.map(String::trim)
                .filter(String::isNotEmpty)
                .toList()
        }

    val tokenizedWords = rawWords
        .map(::tokenizeWord)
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

    val tokenPool = seedableWords
        .flatten()
        .ifEmpty { listOf("A") }

    return WordBank(
        language = language,
        displayName = language.displayName(),
        normalizer = language.normalizer,
        seedableWords = seedableWords,
        tokenPool = tokenPool,
        dictionary = dictionary,
        maxWordTokens = minOf(
            tokenizedWords.maxOfOrNull(List<String>::size) ?: maxSeedLength,
            if (boardSize == 4) 6 else 8,
        ),
    )
}

private fun generateBoard(
    wordBank: WordBank,
    boardSize: Int,
): GeneratedBoard {
    repeat(60) {
        val totalCells = boardSize * boardSize
        val tokens = MutableList(totalCells) {
            wordBank.tokenPool.random()
        }
        val seededWords = mutableListOf<String>()

        val desiredSeedCount = if (boardSize == 4) 2 else 3
        wordBank.seedableWords.shuffled().take(desiredSeedCount).forEach { seedTokens ->
            val path = buildSeedPath(
                boardSize = boardSize,
                pathLength = seedTokens.size,
            ) ?: return@forEach

            seedTokens.forEachIndexed { index, token ->
                tokens[path[index]] = token
            }
            seededWords += seedTokens.joinToString(separator = "")
        }

        val cells = MutableList(totalCells) { index ->
            BoardCell(
                index = index,
                row = index / boardSize,
                col = index % boardSize,
                token = tokens[index],
            )
        }

        val wordPaths = findAllValidWordsOnBoard(
            cells = cells,
            boardSize = boardSize,
            wordBank = wordBank,
        )

        if (selectTargetWords(wordPaths).size == 3) {
            return GeneratedBoard(
                cells = cells,
                seededWords = seededWords,
                wordPaths = wordPaths,
            )
        }
    }

    val fallbackTokens = MutableList(boardSize * boardSize) {
        wordBank.tokenPool.random()
    }
    val fallbackCells = MutableList(boardSize * boardSize) { index ->
        BoardCell(
            index = index,
            row = index / boardSize,
            col = index % boardSize,
            token = fallbackTokens[index],
        )
    }
    return GeneratedBoard(
        cells = fallbackCells,
        seededWords = emptyList(),
        wordPaths = findAllValidWordsOnBoard(
            cells = fallbackCells,
            boardSize = boardSize,
            wordBank = wordBank,
        ),
    )
}

private fun prepareSoloBoardSetup(
    wordBank: WordBank,
    boardSize: Int,
    desiredTokenLengths: List<Int>,
    avoidWords: Set<String> = emptySet(),
): SoloBoardSetup {
    if (desiredTokenLengths.isEmpty()) {
        val board = generateBoard(wordBank = wordBank, boardSize = boardSize)
        return SoloBoardSetup(
            board = board,
            targets = emptyList(),
        )
    }

    repeat(160) {
        val candidateBoard = generateBoard(
            wordBank = wordBank,
            boardSize = boardSize,
        )
        val targets = selectTargetWords(
            wordPaths = candidateBoard.wordPaths,
            desiredTokenLengths = desiredTokenLengths,
            avoidWords = avoidWords,
        )
        if (targets.size == desiredTokenLengths.size) {
            return SoloBoardSetup(
                board = candidateBoard,
                targets = targets,
            )
        }
    }

    val fallbackBoard = generateBoard(wordBank = wordBank, boardSize = boardSize)
    return SoloBoardSetup(
        board = fallbackBoard,
        targets = selectTargetWords(
            wordPaths = fallbackBoard.wordPaths,
            desiredTokenLengths = desiredTokenLengths,
            avoidWords = avoidWords,
        ),
    )
}

private fun buildBoardFromTokens(
    tokens: List<String>,
    wordBank: WordBank,
    boardSize: Int,
): GeneratedBoard {
    val cells = tokens.mapIndexed { index, token ->
        BoardCell(
            index = index,
            row = index / boardSize,
            col = index % boardSize,
            token = token,
        )
    }
    return GeneratedBoard(
        cells = cells,
        seededWords = emptyList(),
        wordPaths = findAllValidWordsOnBoard(
            cells = cells,
            wordBank = wordBank,
            boardSize = boardSize,
        ),
    )
}

private fun replaceFoundWord(
    board: GeneratedBoard,
    wordBank: WordBank,
    boardSize: Int,
    path: List<Int>,
): GeneratedBoard {
    val nextTokens = board.cells.map { it.token }.toMutableList()
    path.forEach { index ->
        nextTokens[index] = wordBank.tokenPool.random()
    }

    val nextCells = nextTokens.mapIndexed { index, token ->
        BoardCell(
            index = index,
            row = index / boardSize,
            col = index % boardSize,
            token = token,
        )
    }

    return GeneratedBoard(
        cells = nextCells,
        seededWords = board.seededWords,
        wordPaths = findAllValidWordsOnBoard(
            cells = nextCells,
            wordBank = wordBank,
            boardSize = boardSize,
        ),
    )
}

private fun buildSeedPath(
    boardSize: Int,
    pathLength: Int,
): List<Int>? {
    val allIndices = (0 until boardSize * boardSize).shuffled()

    fun backtrack(path: List<Int>): List<Int>? {
        if (path.size == pathLength) {
            return path
        }

        val neighbors = neighboringIndices(
            index = path.last(),
            boardSize = boardSize,
        ).shuffled()

        neighbors.forEach { neighbor ->
            if (neighbor !in path) {
                val result = backtrack(path + neighbor)
                if (result != null) {
                    return result
                }
            }
        }

        return null
    }

    allIndices.forEach { start ->
        val result = backtrack(listOf(start))
        if (result != null) {
            return result
        }
    }

    return null
}

private fun neighboringIndices(
    index: Int,
    boardSize: Int,
): List<Int> {
    val row = index / boardSize
    val col = index % boardSize
    val neighbors = mutableListOf<Int>()

    for (rowOffset in -1..1) {
        for (colOffset in -1..1) {
            if (rowOffset == 0 && colOffset == 0) {
                continue
            }

            val nextRow = row + rowOffset
            val nextCol = col + colOffset
            if (nextRow in 0 until boardSize && nextCol in 0 until boardSize) {
                neighbors += nextRow * boardSize + nextCol
            }
        }
    }

    return neighbors
}

private fun findAllValidWordsOnBoard(
    cells: List<BoardCell>,
    wordBank: WordBank,
    boardSize: Int,
): Map<String, List<Int>> {
    val foundWords = mutableMapOf<String, List<Int>>()

    fun search(index: Int, visited: List<Int>, currentTokens: List<String>) {
        val nextTokens = currentTokens + cells[index].token
        if (nextTokens.size > wordBank.maxWordTokens) {
            return
        }

        val candidate = nextTokens.joinToString(separator = "")
        val normalizedCandidate = wordBank.normalizer.normalize(candidate)
        if (normalizedCandidate.isBlank() || !wordBank.dictionary.hasPrefix(normalizedCandidate)) {
            return
        }

        if (
            nextTokens.size >= 3 &&
            wordBank.dictionary.contains(normalizedCandidate) &&
            normalizedCandidate !in foundWords
        ) {
            foundWords[normalizedCandidate] = visited
        }

        neighboringIndices(index, boardSize).forEach { next ->
            if (next !in visited) {
                search(
                    index = next,
                    visited = visited + next,
                    currentTokens = nextTokens,
                )
            }
        }
    }

    cells.indices.forEach { index ->
        search(
            index = index,
            visited = listOf(index),
            currentTokens = emptyList(),
        )
    }

    return foundWords
}

private fun selectTargetWords(
    wordPaths: Map<String, List<Int>>,
    desiredTokenLengths: List<Int>? = null,
    avoidWords: Set<String> = emptySet(),
): List<String> {
    val chosen = mutableListOf<String>()
    val usedIndices = mutableSetOf<Int>()

    val preferred = wordPaths.entries
        .sortedWith(
            compareByDescending<Map.Entry<String, List<Int>>> { it.value.size }
                .thenBy { it.key },
        )

    val desiredLengths = desiredTokenLengths
    if (desiredLengths != null) {
        desiredLengths.forEach { desiredLength ->
            val match = preferred.firstOrNull { (word, path) ->
                word !in avoidWords &&
                    word !in chosen &&
                    path.size == desiredLength &&
                    path.none { it in usedIndices }
            }
            if (match != null) {
                chosen += match.key
                usedIndices += match.value
            }
        }

        if (chosen.size == desiredLengths.size) {
            return chosen
        }

        preferred.forEach { (word, path) ->
            if (word in chosen) {
                return@forEach
            }
            val nextDesiredLength = desiredLengths.getOrNull(chosen.size) ?: return@forEach
            if (word !in avoidWords && path.size == nextDesiredLength && path.none { it in usedIndices }) {
                chosen += word
                usedIndices += path
            }
            if (chosen.size == desiredLengths.size) {
                return chosen
            }
        }

        return chosen
    }

    preferred.forEach { (word, path) ->
        if (word in avoidWords) {
            return@forEach
        }
        if (path.none { it in usedIndices }) {
            chosen += word
            usedIndices += path
        }
        if (chosen.size == 3) {
            return chosen
        }
    }

    if (chosen.size < 3 && avoidWords.isNotEmpty()) {
        preferred.forEach { (word, path) ->
            if (word in chosen) {
                return@forEach
            }
            if (path.none { it in usedIndices }) {
                chosen += word
                usedIndices += path
            }
            if (chosen.size == 3) {
                return chosen
            }
        }
    }

    return chosen
}

private fun soloLevelConfig(level: Int): SoloLevelConfig {
    val normalizedLevel = level.coerceAtLeast(1)
    val lengths = when (normalizedLevel) {
        1 -> List(9) { 3 }
        2 -> List(7) { 3 } + List(2) { 4 }
        3 -> List(6) { 3 } + List(3) { 4 }
        4 -> List(5) { 3 } + List(4) { 4 }
        5 -> List(4) { 3 } + List(4) { 4 } + listOf(5)
        6 -> List(3) { 3 } + List(4) { 4 } + List(2) { 5 }
        7 -> List(2) { 3 } + List(4) { 4 } + List(3) { 5 }
        8 -> listOf(3) + List(3) { 4 } + List(3) { 5 } + List(2) { 6 }
        9 -> List(3) { 4 } + List(4) { 5 } + List(2) { 6 }
        10 -> List(2) { 4 } + List(4) { 5 } + List(3) { 6 }
        11 -> listOf(4) + List(4) { 5 } + List(4) { 6 }
        else -> List(3) { 5 } + List(4) { 6 } + List(2) { 7 }
    }

    return SoloLevelConfig(
        timeLimitSeconds = 150,
        targetTokenLengths = lengths,
    )
}

private fun tokenizeWord(value: String): List<String> {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) {
        return emptyList()
    }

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
            char.isCombiningMarkOrJoiner() || current.last().extendsClusterToNext()
        )

        if (!joinCurrent) {
            flush()
        }

        current.append(char)
    }

    flush()
    return tokens
}

private fun Char.isCombiningMarkOrJoiner(): Boolean {
    return when (Character.getType(this)) {
        Character.NON_SPACING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt() -> true
        else -> this == '\u200D' || this == '\u200C'
    }
}

private fun Char.extendsClusterToNext(): Boolean {
    return this == '\u094D' ||
        this == '\u0BCD' ||
        this == '\u0C4D' ||
        this == '\u0CCD' ||
        this == '\u200D' ||
        this == '\u200C'
}

private fun SupportedLanguage.displayName(): String {
    return when (this) {
        SupportedLanguage.ENGLISH -> "English"
        SupportedLanguage.HINDI -> "Hindi"
        SupportedLanguage.MARATHI -> "Marathi"
        SupportedLanguage.SANSKRIT -> "Sanskrit"
        SupportedLanguage.TAMIL -> "Tamil"
        SupportedLanguage.TELUGU -> "Telugu"
        SupportedLanguage.TULU -> "Tulu"
        SupportedLanguage.ODIA -> "Odia"
    }
}

@Preview(showBackground = true)
@Composable
private fun WordGameBoardPreview() {
    IndiaWordsTheme {
        WordGameBoardRoute(
            username = "Jyoti",
            opponentName = "Arun",
            gameMode = GameMode.VS,
            language = SupportedLanguage.ENGLISH,
            boardSize = 4,
            onBack = {},
            onGoHome = {},
        )
    }
}
