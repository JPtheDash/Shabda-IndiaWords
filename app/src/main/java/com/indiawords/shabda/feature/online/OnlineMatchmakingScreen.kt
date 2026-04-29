package com.indiawords.shabda.feature.online

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.indiawords.shabda.engine.dictionary.SupportedLanguage

@Composable
fun OnlineMatchmakingRoute(
    username: String,
    language: SupportedLanguage,
    boardSize: Int,
    initialRoomCode: String,
    onBack: () -> Unit,
    onRoomAssigned: (String) -> Unit,
    onStartMatch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var roomCode by remember(initialRoomCode) { mutableStateOf(initialRoomCode) }
    var roomState by remember(initialRoomCode) { mutableStateOf<OnlineRoomState?>(null) }
    var status by remember(initialRoomCode) { mutableStateOf("Scanning arena...") }
    var didLaunchSearch by remember(initialRoomCode) { mutableStateOf(initialRoomCode.isNotBlank()) }
    var shouldCancelMatch by remember(initialRoomCode) { mutableStateOf(initialRoomCode.isBlank()) }

    LaunchedEffect(initialRoomCode, username, language, boardSize) {
        if (roomCode.isBlank() && !didLaunchSearch) {
            didLaunchSearch = true
            status = "Finding a live rival..."
            OnlineRoomService.beginQuickMatch(
                context = context,
                username = username,
                language = language,
                boardSize = boardSize,
                onWaiting = { code ->
                    roomCode = code
                    onRoomAssigned(code)
                    status = "Waiting for rival..."
                },
                onMatched = { code ->
                    shouldCancelMatch = false
                    roomCode = code
                    onRoomAssigned(code)
                    onStartMatch(code)
                },
                onError = { error ->
                    status = error
                },
            )
        }
    }

    DisposableEffect(roomCode) {
        val registration = if (roomCode.isNotBlank()) {
            OnlineRoomService.observeRoom(
                code = roomCode,
                onUpdate = { state ->
                    roomState = state
                    status = state?.status ?: status
                    if (state?.phase == "playing") {
                        shouldCancelMatch = false
                        onStartMatch(roomCode)
                    }
                },
                onError = { error ->
                    status = error
                },
            )
        } else {
            null
        }

        onDispose {
            registration?.remove()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (shouldCancelMatch) {
                OnlineRoomService.cancelQuickMatch(roomCode)
            }
        }
    }

    OnlineMatchmakingScreen(
        username = username,
        roomCode = roomCode,
        status = status,
        language = language,
        boardSize = boardSize,
        rivalName = roomState?.guestName
            ?.takeIf { it.isNotBlank() && it != username }
            ?: roomState?.hostName
                ?.takeIf { it.isNotBlank() && it != username }
            ?: "Searching...",
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
private fun OnlineMatchmakingScreen(
    username: String,
    rivalName: String,
    status: String,
    roomCode: String,
    language: SupportedLanguage,
    boardSize: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF12070B),
                        Color(0xFF220B13),
                        Color(0xFF320D18),
                        Color(0xFF49101F),
                    ),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        OutlinedButton(
            onClick = onBack,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFB1C5)),
        ) {
            Text("Back")
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Quick Match",
            style = MaterialTheme.typography.labelLarge,
            color = Color(0xFFFF8BAA),
            letterSpacing = 1.6.sp,
        )
        Text(
            text = "Finding worthy opponent",
            style = MaterialTheme.typography.displayMedium,
            color = Color(0xFFFFEFF4),
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            text = "${language.name.lowercase().replaceFirstChar(Char::titlecase)} • ${boardSize}x$boardSize arena",
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFFE8B7C5),
            modifier = Modifier.padding(top = 10.dp),
        )

        Spacer(modifier = Modifier.height(26.dp))

        Surface(
            color = Color(0xFF1A0E16),
            shape = RoundedCornerShape(34.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = Color(0x44FF4D7D),
                    shape = RoundedCornerShape(34.dp),
                ),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 24.dp),
            ) {
                MatchPulseVisual(
                    playerName = username,
                    rivalName = rivalName,
                )

                Spacer(modifier = Modifier.height(18.dp))

                StatusChip(
                    text = status,
                    glow = Color(0xFFFD4F7C),
                )

                if (roomCode.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Arena code $roomCode",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCB93A6),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Surface(
            color = Color(0x331A0E16),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(18.dp),
            ) {
                Text(
                    text = "Live queue perks",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFFFEFF4),
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Instant pairing, shared board, same target words, crimson battle glow.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFE4BAC6),
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFB3123F),
                contentColor = Color(0xFFFFF4F6),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Cancel Search")
        }
    }
}

@Composable
private fun MatchPulseVisual(
    playerName: String,
    rivalName: String,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "quick-match")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse",
    )
    val beam by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "beam",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(230.dp),
    ) {
        Canvas(
            modifier = Modifier.fillMaxSize(),
        ) {
            val left = Offset(size.width * 0.24f, size.height * 0.52f)
            val right = Offset(size.width * 0.76f, size.height * 0.52f)
            val center = Offset(
                x = left.x + (right.x - left.x) * beam,
                y = left.y,
            )

            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color(0x55FF5B85), Color(0xAAFF4D7D), Color(0x55FF5B85)),
                ),
                start = left,
                end = right,
                strokeWidth = 10f,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = Color(0x55FF4D7D),
                radius = 42.dp.toPx() * pulse,
                center = left,
                style = Stroke(width = 4.dp.toPx()),
            )
            drawCircle(
                color = Color(0x44FF87A6),
                radius = 42.dp.toPx() * pulse,
                center = right,
                style = Stroke(width = 4.dp.toPx()),
            )
            drawCircle(
                color = Color(0xFFFF4D7D),
                radius = 9.dp.toPx(),
                center = center,
            )
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
        ) {
            MatchPlayerOrb(
                name = playerName,
                accent = Color(0xFFFF5D86),
                subtitle = "You",
            )
            MatchPlayerOrb(
                name = rivalName,
                accent = Color(0xFFFF9EB5),
                subtitle = "Rival",
            )
        }
    }
}

@Composable
private fun MatchPlayerOrb(
    name: String,
    accent: Color,
    subtitle: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(92.dp)
                .background(
                    brush = Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.8f), Color(0xFF2A0E17)),
                    ),
                    shape = CircleShape,
                )
                .border(2.dp, accent, CircleShape),
        ) {
            Text(
                text = name.take(1).uppercase(),
                style = MaterialTheme.typography.displayMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelLarge,
            color = Color(0xFFFF9BB4),
        )
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            color = Color(0xFFFFEFF4),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun StatusChip(
    text: String,
    glow: Color,
) {
    Surface(
        color = Color(0xFF31111D),
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier
            .border(
                width = 1.dp,
                color = glow.copy(alpha = 0.6f),
                shape = RoundedCornerShape(999.dp),
            ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = Color(0xFFFFE7EE),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
        )
    }
}
