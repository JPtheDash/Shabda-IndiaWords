package com.indiawords.shabda.feature.welcome

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.indiawords.shabda.R
import com.indiawords.shabda.ui.theme.IndiaWordsTheme

@Composable
fun IndiaWordsWelcomeRoute(
    onNewGameClick: () -> Unit,
    onLoadGameClick: () -> Unit,
    onPlayWithFriendClick: () -> Unit,
    onBadgesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    hasSavedGame: Boolean,
    username: String,
    modifier: Modifier = Modifier,
) {
    IndiaWordsWelcomeScreen(
        onNewGameClick = onNewGameClick,
        onLoadGameClick = onLoadGameClick,
        onPlayWithFriendClick = onPlayWithFriendClick,
        onBadgesClick = onBadgesClick,
        onSettingsClick = onSettingsClick,
        hasSavedGame = hasSavedGame,
        username = username,
        modifier = modifier,
    )
}

@Composable
fun IndiaWordsWelcomeScreen(
    onNewGameClick: () -> Unit,
    onLoadGameClick: () -> Unit,
    onPlayWithFriendClick: () -> Unit,
    onBadgesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    hasSavedGame: Boolean,
    username: String,
    modifier: Modifier = Modifier,
) {
    val spacing = IndiaWordsTheme.spacing
    var showHowToPlay by remember { mutableStateOf(false) }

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
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.shabda_logo),
            contentDescription = "ShAbDa logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        )

        Spacer(modifier = Modifier.height(spacing.space24))

        if (username.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = IndiaWordsTheme.shapes.card,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = spacing.borderThin,
                        color = MaterialTheme.colorScheme.outline,
                        shape = IndiaWordsTheme.shapes.card,
                    ),
            ) {
                Text(
                    text = "Welcome back, $username",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = spacing.cardPadding, vertical = spacing.space14),
                )
            }

            Spacer(modifier = Modifier.height(spacing.space20))
        }

        Button(
            onClick = onNewGameClick,
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = Color(0xFFB3123F),
                contentColor = Color(0xFFFFF4F6),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            androidx.compose.material3.Text(text = "New Game")
        }

        Spacer(modifier = Modifier.height(spacing.space12))

        Button(
            onClick = onPlayWithFriendClick,
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = Color(0xFF8F1032),
                contentColor = Color(0xFFFFF4F6),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            androidx.compose.material3.Text(text = "VS Mode")
        }

        Spacer(modifier = Modifier.height(spacing.space12))

        OutlinedButton(
            onClick = onLoadGameClick,
            enabled = hasSavedGame,
            modifier = Modifier.fillMaxWidth(),
        ) {
            androidx.compose.material3.Text(text = if (hasSavedGame) "Continue" else "Continue (Unavailable)")
        }

        Spacer(modifier = Modifier.height(spacing.space12))

        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.space12),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedButton(
                onClick = {
                    showHowToPlay = !showHowToPlay
                },
                modifier = Modifier.weight(1f),
            ) {
                androidx.compose.material3.Text(text = "How To Play")
            }

            OutlinedButton(
                onClick = onSettingsClick,
                modifier = Modifier.weight(1f),
            ) {
                androidx.compose.material3.Text(text = "Settings")
            }
        }

        Spacer(modifier = Modifier.height(spacing.space12))

        if (showHowToPlay) {
            AlertDialog(
                onDismissRequest = {
                    showHowToPlay = false
                },
                title = {
                    Text(
                        text = "How To Play",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                text = {
                    Text(
                        text = "Drag across adjacent tiles to build words. Find the top target words, earn coins, and keep the chain moving.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showHowToPlay = false
                        },
                    ) {
                        Text("Let's Go")
                    }
                },
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun IndiaWordsWelcomeScreenPreview() {
    IndiaWordsTheme {
        IndiaWordsWelcomeScreen(
            onNewGameClick = {},
            onLoadGameClick = {},
            onPlayWithFriendClick = {},
            onBadgesClick = {},
            onSettingsClick = {},
            hasSavedGame = true,
            username = "Jyoti",
        )
    }
}
