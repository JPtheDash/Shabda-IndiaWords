package com.indiawords.shabda.feature.setup

import com.indiawords.shabda.GameMode
import com.indiawords.shabda.VsPlayType
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.indiawords.shabda.engine.dictionary.SupportedLanguage
import com.indiawords.shabda.ui.theme.IndiaWordsTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewGameSetupRoute(
    gameMode: GameMode,
    vsPlayType: VsPlayType,
    username: String,
    playerTwoName: String,
    selectedLanguage: SupportedLanguage,
    selectedBoardSize: Int,
    selectedLevel: Int,
    highestUnlockedLevel: Int,
    onUsernameChanged: (String) -> Unit,
    onPlayerTwoNameChanged: (String) -> Unit,
    onVsPlayTypeChanged: (VsPlayType) -> Unit,
    facebookConnected: Boolean,
    onFacebookConnectClick: () -> Unit,
    onFacebookSkipClick: () -> Unit,
    onLanguageSelected: (SupportedLanguage) -> Unit,
    onLevelSelected: (Int) -> Unit,
    onBoardSizeSelected: (Int) -> Unit,
    onStartGame: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = IndiaWordsTheme.spacing
    var expanded by remember { mutableStateOf(false) }
    LaunchedEffect(selectedBoardSize) {
        if (selectedBoardSize != 5) {
            onBoardSizeSelected(5)
        }
    }

    if (gameMode == GameMode.SOLO) {
        SoloPremiumSetupRoute(
            username = username,
            facebookConnected = facebookConnected,
            selectedLanguage = selectedLanguage,
            selectedLevel = selectedLevel,
            highestUnlockedLevel = highestUnlockedLevel,
            onUsernameChanged = onUsernameChanged,
            onFacebookConnectClick = onFacebookConnectClick,
            onFacebookSkipClick = onFacebookSkipClick,
            onLanguageSelected = onLanguageSelected,
            onLevelSelected = onLevelSelected,
            onStartGame = onStartGame,
            onBack = onBack,
            modifier = modifier,
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF12070B),
                        Color(0xFF220B13),
                        Color(0xFF320D18),
                    ),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.screenVertical),
    ) {
        OutlinedButton(
            onClick = onBack,
        ) {
            Text("Back")
        }

        Spacer(modifier = Modifier.height(spacing.space24))

        Text(
            text = if (gameMode == GameMode.VS) "VS Mode" else "Player setup",
            style = MaterialTheme.typography.headlineMedium,
            color = Color(0xFFFFEFF4),
        )
        Text(
            text = if (gameMode == GameMode.VS) {
                "Pick a battle style, choose a language, then dive into a sharper duel."
            } else {
                "Add your name, connect Facebook or skip, then choose a language."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFFE3B7C4),
            modifier = Modifier.padding(top = spacing.space12),
        )

        Spacer(modifier = Modifier.height(spacing.space24))

        if (gameMode == GameMode.VS) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color(0xFF1A0E16),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = Color(0x44B3123F),
                        shape = RoundedCornerShape(26.dp),
                    ),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(spacing.space12),
                    modifier = Modifier.padding(18.dp),
                ) {
                    Text(
                        text = "Choose battle style",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFFFFEFF4),
                    )
                    Text(
                        text = "Local for one device, Quick Match for instant opponent, Invite for private code battle.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFE3B7C4),
                    )

                    VsModeCard(
                        title = "Pass & Play",
                        subtitle = "Two players. One phone. Fast handoff rounds.",
                        selected = vsPlayType == VsPlayType.LOCAL,
                        onClick = { onVsPlayTypeChanged(VsPlayType.LOCAL) },
                    )
                    VsModeCard(
                        title = "Quick Match",
                        subtitle = "Find an online rival and jump in right away.",
                        selected = vsPlayType == VsPlayType.ONLINE,
                        onClick = { onVsPlayTypeChanged(VsPlayType.ONLINE) },
                    )
                    VsModeCard(
                        title = "Private Invite",
                        subtitle = "Create a room code and bring your own friend.",
                        selected = vsPlayType == VsPlayType.INVITE,
                        onClick = { onVsPlayTypeChanged(VsPlayType.INVITE) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.space24))
        }

        SectionWell(
            title = if (gameMode == GameMode.VS) "Player 1" else "Name",
        ) {
            OutlinedTextField(
                value = username,
                onValueChange = onUsernameChanged,
                label = { Text(if (gameMode == GameMode.VS) "Player 1" else "Name") },
                placeholder = { Text(if (gameMode == GameMode.VS) "Enter player one" else "Enter your name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (gameMode == GameMode.VS && vsPlayType == VsPlayType.LOCAL) {
            Spacer(modifier = Modifier.height(spacing.space12))

            SectionWell(
                title = "Player 2",
            ) {
                OutlinedTextField(
                    value = playerTwoName,
                    onValueChange = onPlayerTwoNameChanged,
                    label = { Text("Player 2") },
                    placeholder = { Text("Enter player two") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.space24))

        if (gameMode == GameMode.SOLO) {
            SectionWell(
                title = "Facebook",
            ) {
                Text(
                    text = if (facebookConnected) {
                        "Facebook login page opened. Come back and play anytime."
                    } else {
                        "Connect with Facebook before game, or skip below."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(spacing.space12))

                Button(
                    onClick = onFacebookConnectClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (facebookConnected) "Open Facebook Again" else "Connect To Facebook")
                }

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedButton(
                    onClick = onFacebookSkipClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Skip For Now")
                }
            }

            Spacer(modifier = Modifier.height(spacing.space24))
        }

        SectionWell(
            title = "Language",
        ) {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded },
            ) {
                OutlinedTextField(
                    value = selectedLanguage.displayName(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Language") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                )

                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    SupportedLanguage.entries.forEach { language ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = language.displayName(),
                                        style = MaterialTheme.typography.titleLarge,
                                    )
                                    Text(
                                        text = language.sourceLabel,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                            onClick = {
                                onLanguageSelected(language)
                                expanded = false
                            },
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.space24))

        if (gameMode == GameMode.SOLO) {
            SectionWell(
                title = "Level Ladder",
            ) {
                Text(
                    text = "9 words • 150 seconds",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(spacing.space12))

                LevelLadder(
                    selectedLevel = selectedLevel,
                    highestUnlockedLevel = highestUnlockedLevel,
                    onLevelSelected = onLevelSelected,
                )
            }

            Spacer(modifier = Modifier.height(spacing.space24))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = spacing.cardPadding, vertical = spacing.space14),
                ) {
                    Text(
                        text = "Selected language",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = selectedLanguage.displayName(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Text(
                        text = selectedLanguage.sourceLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Text(
                        text = "Board fixed to 5 x 5",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.space12))

        Button(
            onClick = onStartGame,
            enabled = username.trim().isNotEmpty() &&
                (
                    gameMode == GameMode.SOLO ||
                        vsPlayType != VsPlayType.LOCAL ||
                        playerTwoName.trim().isNotEmpty()
                    ),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFB3123F),
                contentColor = Color(0xFFFFF4F6),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                if (gameMode == GameMode.VS && vsPlayType == VsPlayType.LOCAL) {
                    "Start VS: ${username.ifBlank { "P1" }} vs ${playerTwoName.ifBlank { "P2" }}"
                } else if (gameMode == GameMode.VS && vsPlayType == VsPlayType.ONLINE) {
                    "Find Online Match"
                } else if (gameMode == GameMode.VS) {
                    "Open Invite Room"
                } else {
                    "Start ${selectedLanguage.displayName()} for ${username.ifBlank { "player" }}"
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SoloPremiumSetupRoute(
    username: String,
    facebookConnected: Boolean,
    selectedLanguage: SupportedLanguage,
    selectedLevel: Int,
    highestUnlockedLevel: Int,
    onUsernameChanged: (String) -> Unit,
    onFacebookConnectClick: () -> Unit,
    onFacebookSkipClick: () -> Unit,
    onLanguageSelected: (SupportedLanguage) -> Unit,
    onLevelSelected: (Int) -> Unit,
    onStartGame: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = IndiaWordsTheme.spacing
    var step by remember { mutableIntStateOf(0) }
    var expanded by remember { mutableStateOf(false) }
    val finalStepScroll = rememberScrollState()

    fun goBack() {
        if (step == 0) {
            onBack()
        } else {
            step -= 1
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF12070B),
                        Color(0xFF220B13),
                        Color(0xFF320D18),
                    ),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.screenVertical),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(180.dp)
                .graphicsLayer {
                    alpha = 0.65f
                    translationX = 40f
                    translationY = -30f
                }
                .clip(RoundedCornerShape(90.dp))
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x55FF3C6E), Color.Transparent),
                    ),
                ),
        )

        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            OutlinedButton(onClick = ::goBack) {
                Text(if (step == 0) "Back" else "Previous")
            }

            Spacer(modifier = Modifier.height(spacing.space24))

            Text(
                text = "New Game",
                style = MaterialTheme.typography.displayMedium,
                color = Color(0xFFFFEFF4),
            )
            Text(
                text = "Smooth setup. One choice at a time.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFE3B7C4),
                modifier = Modifier.padding(top = 8.dp),
            )

            Spacer(modifier = Modifier.height(spacing.space20))

            SetupStepIndicator(
                currentStep = step,
                stepCount = 4,
            )

            Spacer(modifier = Modifier.height(spacing.space24))

            Crossfade(
                targetState = step,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "solo-setup-step",
            ) { currentStep ->
                when (currentStep) {
                    0 -> PremiumStageCard(
                        eyebrow = "",
                        title = "What should we call you?",
                        subtitle = "Your name sits on every run, score, and star ladder.",
                    ) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = onUsernameChanged,
                            label = { Text("Name") },
                            placeholder = { Text("Enter your player name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Spacer(modifier = Modifier.height(spacing.space20))

                        Button(
                            onClick = { step = 1 },
                            enabled = username.trim().isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFB3123F),
                                contentColor = Color(0xFFFFF4F6),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Continue")
                        }
                    }

                    1 -> PremiumStageCard(
                        eyebrow = "",
                        title = "Connect your profile",
                        subtitle = "Pull your social identity in, or skip and stay focused on play.",
                    ) {
                        Surface(
                            color = Color(0xFF21111A),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                            ) {
                                Text(
                                    text = if (facebookConnected) "Facebook ready" else "Facebook optional",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color(0xFFFFEFF4),
                                )
                                Text(
                                    text = if (facebookConnected) {
                                        "Login page opened. You can jump ahead now."
                                    } else {
                                        "Connect for identity sync, or skip for a clean guest flow."
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color(0xFFE3B7C4),
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(spacing.space20))

                        Button(
                            onClick = {
                                onFacebookConnectClick()
                                step = 2
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFB3123F),
                                contentColor = Color(0xFFFFF4F6),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (facebookConnected) "Open Facebook Again" else "Connect To Facebook")
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = {
                                onFacebookSkipClick()
                                step = 2
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFFFFA9C0),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Skip For Now")
                        }
                    }

                    2 -> PremiumStageCard(
                        eyebrow = "",
                        title = "Choose your language",
                        subtitle = "One board, one language, one clean script feel.",
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = !expanded },
                        ) {
                            OutlinedTextField(
                                value = selectedLanguage.displayName(),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Language") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(),
                            )

                            ExposedDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                            ) {
                                SupportedLanguage.entries.forEach { language ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = language.displayName(),
                                                    style = MaterialTheme.typography.titleLarge,
                                                )
                                                Text(
                                                    text = language.sourceLabel,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        },
                                        onClick = {
                                            onLanguageSelected(language)
                                            expanded = false
                                        },
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(spacing.space20))

                        Surface(
                            color = Color(0xFF21111A),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                            ) {
                                Text(
                                    text = selectedLanguage.displayName(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color(0xFFFFEFF4),
                                )
                                Text(
                                    text = "${selectedLanguage.sourceLabel} • premium 5 x 5 board",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color(0xFFE3B7C4),
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(spacing.space20))

                        Button(
                            onClick = { step = 3 },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFB3123F),
                                contentColor = Color(0xFFFFF4F6),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Continue")
                        }
                    }

                    else -> PremiumStageCard(
                        eyebrow = "",
                        title = "Choose your trail",
                        subtitle = "Start at L1. Clear levels to wake the path ahead.",
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(finalStepScroll),
                        ) {
                            Surface(
                                color = Color(0xFF21111A),
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                ) {
                                    Text(
                                        text = "5 x 5 crimson run",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFFFF8EAD),
                                    )
                                    Text(
                                        text = "9 words • 150 seconds",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = Color(0xFFE3B7C4),
                                        modifier = Modifier.padding(top = 6.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            LevelLadder(
                                selectedLevel = selectedLevel,
                                highestUnlockedLevel = highestUnlockedLevel,
                                onLevelSelected = onLevelSelected,
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            HorizontalDivider(color = Color(0x33AA3558))

                            Spacer(modifier = Modifier.height(18.dp))

                            Surface(
                                color = Color(0xFF2B121D),
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 16.dp),
                                ) {
                                    Column {
                                        Text(
                                            text = "L$selectedLevel",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = Color(0xFFFFEFF4),
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = selectedLanguage.displayName(),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = Color(0xFFE3B7C4),
                                        )
                                    }
                                    Surface(
                                        color = Color(0xFF441525),
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Text(
                                            text = if (selectedLevel <= highestUnlockedLevel) "Ready" else "Locked",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color(0xFFFFB7CA),
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (step == 3) {
                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onStartGame,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB3123F),
                        contentColor = Color(0xFFFFF4F6),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Start Level L$selectedLevel")
                }
            }
        }
    }
}

@Composable
private fun BoardSizeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = modifier
            .background(
                color = Color.Transparent,
                shape = RoundedCornerShape(18.dp),
            )
            .then(
                Modifier
                    .border(
                        width = IndiaWordsTheme.spacing.borderThin,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                        shape = RoundedCornerShape(18.dp),
                    )
                    .clickable(onClick = onClick),
            ),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(vertical = 18.dp, horizontal = 16.dp),
        )
    }
}

@Composable
private fun VsModeCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (selected) Color(0xFF3A101C) else Color(0xFF24111A),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (selected) Color(0xFFFF5C86) else Color(0x443B2A30),
                shape = RoundedCornerShape(22.dp),
            )
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = Color(0xFFFFEFF4),
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) Color(0xFFFFB8CA) else Color(0xFFCFA8B5),
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun SectionWell(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = IndiaWordsTheme.spacing.cardPadding, vertical = IndiaWordsTheme.spacing.space14),
            content = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(10.dp))
                content()
            },
        )
    }
}

@Composable
private fun SetupStepIndicator(
    currentStep: Int,
    stepCount: Int,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        repeat(stepCount) { index ->
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = when {
                    index == currentStep -> Color(0xFFFF4D7D)
                    index < currentStep -> Color(0xFFB3123F)
                    else -> Color(0xFF2A1820)
                },
                modifier = Modifier.weight(1f),
            ) {
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun PremiumStageCard(
    eyebrow: String,
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = Color(0xFF1A0E16),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = Color(0x44B3123F),
                shape = RoundedCornerShape(30.dp),
            ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 24.dp),
        ) {
            if (eyebrow.isNotBlank()) {
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFFF7A9E),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.displayMedium,
                color = Color(0xFFFFEFF4),
                modifier = Modifier.padding(top = if (eyebrow.isBlank()) 0.dp else 10.dp),
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFE3B7C4),
                modifier = Modifier.padding(top = 10.dp, bottom = 24.dp),
            )
            content()
        }
    }
}

@Composable
private fun LevelLadder(
    selectedLevel: Int,
    highestUnlockedLevel: Int,
    onLevelSelected: (Int) -> Unit,
) {
    Surface(
        color = Color(0xFF160C13),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
        ) {
            listOf(
                listOf(1, 2, 3),
                listOf(4, 5, 6),
                listOf(7, 8, 9),
                listOf(10, 11, 12),
            ).forEachIndexed { rowIndex, rowLevels ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    rowLevels.forEach { level ->
                        LevelGem(
                            level = level,
                            selected = level == selectedLevel,
                            enabled = level <= highestUnlockedLevel,
                            onClick = { onLevelSelected(level) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelGem(
    level: Int,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = when {
            selected -> Color(0xFF4A1424)
            enabled -> Color(0xFF251019)
            else -> Color(0xFF171A22)
        },
        modifier = Modifier
            .then(modifier)
            .then(
                if (enabled) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            )
            .border(
                width = IndiaWordsTheme.spacing.borderThin,
                color = when {
                    selected -> Color(0xFFFF5C86)
                    enabled -> Color(0xFF6D233C)
                    else -> Color(0xFF2B3240)
                },
                shape = RoundedCornerShape(24.dp),
            ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.radialGradient(
                        colors = when {
                            selected -> listOf(Color(0x66FF4D7D), Color.Transparent)
                            enabled -> listOf(Color(0x33B3123F), Color.Transparent)
                            else -> listOf(Color(0x11111111), Color.Transparent)
                        },
                    ),
                )
                .padding(horizontal = 10.dp, vertical = 16.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "L$level",
                    style = MaterialTheme.typography.titleMedium,
                    color = when {
                        selected -> Color(0xFFFFEEF3)
                        enabled -> Color(0xFFFFB1C5)
                        else -> Color(0xFF7B8497)
                    },
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = when {
                        selected -> "Play"
                        enabled -> "Open"
                        else -> "Locked"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        selected -> Color(0xFFFF9BB4)
                        enabled -> Color(0xFFCE8BA1)
                        else -> Color(0xFF5A6270)
                    },
                )
            }
        }
    }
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
private fun NewGameSetupPreview() {
    IndiaWordsTheme {
        NewGameSetupRoute(
            gameMode = GameMode.SOLO,
            vsPlayType = VsPlayType.LOCAL,
            username = "Jyoti",
            playerTwoName = "",
            selectedLanguage = SupportedLanguage.HINDI,
            selectedBoardSize = 5,
            selectedLevel = 3,
            highestUnlockedLevel = 1,
            onUsernameChanged = {},
            onPlayerTwoNameChanged = {},
            onVsPlayTypeChanged = {},
            facebookConnected = false,
            onFacebookConnectClick = {},
            onFacebookSkipClick = {},
            onLanguageSelected = {},
            onLevelSelected = {},
            onBoardSizeSelected = {},
            onStartGame = {},
            onBack = {},
        )
    }
}
