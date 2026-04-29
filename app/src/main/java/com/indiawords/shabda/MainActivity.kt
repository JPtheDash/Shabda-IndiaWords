package com.indiawords.shabda

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.indiawords.shabda.engine.dictionary.SupportedLanguage
import com.indiawords.shabda.feature.gameplay.WordGameBoardRoute
import com.indiawords.shabda.feature.online.OnlineMatchmakingRoute
import com.indiawords.shabda.feature.online.OnlineRoomRoute
import com.indiawords.shabda.feature.settings.SettingsRoute
import com.indiawords.shabda.feature.setup.NewGameSetupRoute
import com.indiawords.shabda.feature.welcome.IndiaWordsWelcomeRoute
import com.indiawords.shabda.ui.theme.IndiaWordsTheme
import com.indiawords.shabda.ui.theme.ThemeMode

private enum class AppScreen {
    WELCOME,
    SETUP,
    GAME,
    SETTINGS,
    MATCHMAKING,
    ROOM,
}

enum class GameMode {
    SOLO,
    VS,
}

enum class VsPlayType {
    LOCAL,
    ONLINE,
    INVITE,
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            var themeModeName by rememberSaveable { mutableStateOf(ThemeMode.DARK.name) }

            IndiaWordsTheme(
                darkTheme = ThemeMode.valueOf(themeModeName) == ThemeMode.DARK,
            ) {
                var currentScreen by rememberSaveable { mutableStateOf(AppScreen.WELCOME) }
                var selectedLanguageName by rememberSaveable {
                    mutableStateOf(SupportedLanguage.ENGLISH.name)
                }
                var selectedBoardSize by rememberSaveable { mutableIntStateOf(5) }
                var selectedLevel by rememberSaveable { mutableIntStateOf(1) }
                var highestUnlockedLevel by rememberSaveable { mutableIntStateOf(1) }
                var username by rememberSaveable { mutableStateOf("") }
                var playerTwoName by rememberSaveable { mutableStateOf("") }
                var gameModeName by rememberSaveable { mutableStateOf(GameMode.SOLO.name) }
                var vsPlayTypeName by rememberSaveable { mutableStateOf(VsPlayType.LOCAL.name) }
                var musicEnabled by rememberSaveable { mutableStateOf(true) }
                var musicVolume by rememberSaveable { mutableStateOf(0.7f) }
                var facebookConnected by rememberSaveable { mutableStateOf(false) }
                var activeRoomCode by rememberSaveable { mutableStateOf("") }

                when (currentScreen) {
                    AppScreen.WELCOME -> {
                        IndiaWordsWelcomeRoute(
                            onNewGameClick = {
                                gameModeName = GameMode.SOLO.name
                                vsPlayTypeName = VsPlayType.LOCAL.name
                                selectedBoardSize = 5
                                currentScreen = AppScreen.SETUP
                            },
                            onLoadGameClick = {
                                currentScreen = if (username.isBlank()) AppScreen.SETUP else AppScreen.GAME
                            },
                            onPlayWithFriendClick = {
                                gameModeName = GameMode.VS.name
                                vsPlayTypeName = VsPlayType.LOCAL.name
                                selectedBoardSize = 5
                                currentScreen = AppScreen.SETUP
                            },
                            onBadgesClick = {},
                            onSettingsClick = {
                                currentScreen = AppScreen.SETTINGS
                            },
                            hasSavedGame = username.isNotBlank(),
                            username = username,
                        )
                    }

                    AppScreen.SETUP -> {
                        NewGameSetupRoute(
                            gameMode = GameMode.valueOf(gameModeName),
                            vsPlayType = VsPlayType.valueOf(vsPlayTypeName),
                            username = username,
                            playerTwoName = playerTwoName,
                            selectedLanguage = SupportedLanguage.valueOf(selectedLanguageName),
                            selectedBoardSize = selectedBoardSize,
                            selectedLevel = selectedLevel,
                            highestUnlockedLevel = highestUnlockedLevel,
                            onUsernameChanged = { value ->
                                username = value
                            },
                            onPlayerTwoNameChanged = { value ->
                                playerTwoName = value
                            },
                            onVsPlayTypeChanged = { value ->
                                vsPlayTypeName = value.name
                            },
                            facebookConnected = facebookConnected,
                            onFacebookConnectClick = {
                                facebookConnected = true
                            },
                            onFacebookSkipClick = {
                                facebookConnected = false
                            },
                            onLanguageSelected = { language ->
                                selectedLanguageName = language.name
                            },
                            onLevelSelected = { level ->
                                if (level <= highestUnlockedLevel) {
                                    selectedLevel = level
                                }
                            },
                            onBoardSizeSelected = { boardSize ->
                                selectedBoardSize = boardSize
                            },
                            onStartGame = {
                                currentScreen = if (GameMode.valueOf(gameModeName) == GameMode.VS) {
                                    when (VsPlayType.valueOf(vsPlayTypeName)) {
                                        VsPlayType.LOCAL -> AppScreen.GAME
                                        VsPlayType.ONLINE -> AppScreen.MATCHMAKING
                                        VsPlayType.INVITE -> AppScreen.ROOM
                                    }
                                } else {
                                    AppScreen.GAME
                                }
                            },
                            onBack = {
                                currentScreen = AppScreen.WELCOME
                            },
                        )
                    }

                    AppScreen.SETTINGS -> {
                        SettingsRoute(
                            musicEnabled = musicEnabled,
                            musicVolume = musicVolume,
                            themeMode = ThemeMode.valueOf(themeModeName),
                            facebookConnected = facebookConnected,
                            onMusicEnabledChange = { musicEnabled = it },
                            onMusicVolumeChange = { musicVolume = it },
                            onThemeModeChange = { themeModeName = it.name },
                            onFacebookConnectClick = {
                                facebookConnected = !facebookConnected
                            },
                            onBack = {
                                currentScreen = AppScreen.WELCOME
                            },
                        )
                    }

                    AppScreen.MATCHMAKING -> {
                        OnlineMatchmakingRoute(
                            username = username.ifBlank { "Player" },
                            language = SupportedLanguage.valueOf(selectedLanguageName),
                            boardSize = selectedBoardSize,
                            initialRoomCode = activeRoomCode,
                            onBack = {
                                activeRoomCode = ""
                                currentScreen = AppScreen.SETUP
                            },
                            onRoomAssigned = { code ->
                                activeRoomCode = code
                            },
                            onStartMatch = { code ->
                                activeRoomCode = code
                                currentScreen = AppScreen.GAME
                            },
                        )
                    }

                    AppScreen.ROOM -> {
                        OnlineRoomRoute(
                            username = username.ifBlank { "Player" },
                            language = SupportedLanguage.valueOf(selectedLanguageName),
                            boardSize = selectedBoardSize,
                            initialRoomCode = activeRoomCode,
                            onBack = {
                                currentScreen = AppScreen.SETUP
                            },
                            onStartMatch = { code ->
                                activeRoomCode = code
                                currentScreen = AppScreen.GAME
                            },
                        )
                    }

                    AppScreen.GAME -> {
                        WordGameBoardRoute(
                            username = username.ifBlank { "Player" },
                            opponentName = playerTwoName.ifBlank { "Friend" },
                            gameMode = GameMode.valueOf(gameModeName),
                            onlineRoomCode = activeRoomCode.ifBlank { null }
                                ?.takeIf { VsPlayType.valueOf(vsPlayTypeName) == VsPlayType.ONLINE },
                            language = SupportedLanguage.valueOf(selectedLanguageName),
                            boardSize = selectedBoardSize,
                            selectedLevel = selectedLevel,
                            onLevelUnlocked = { unlockedLevel ->
                                if (unlockedLevel > highestUnlockedLevel) {
                                    highestUnlockedLevel = unlockedLevel
                                }
                            },
                            onBack = {
                                currentScreen = if (
                                    activeRoomCode.isNotBlank() &&
                                    VsPlayType.valueOf(vsPlayTypeName) == VsPlayType.INVITE
                                ) {
                                    AppScreen.ROOM
                                } else if (
                                    activeRoomCode.isNotBlank() &&
                                    VsPlayType.valueOf(vsPlayTypeName) == VsPlayType.ONLINE
                                ) {
                                    activeRoomCode = ""
                                    AppScreen.SETUP
                                } else {
                                    AppScreen.SETUP
                                }
                            },
                            onGoHome = {
                                activeRoomCode = ""
                                currentScreen = AppScreen.WELCOME
                            },
                        )
                    }
                }
            }
        }
    }
}
