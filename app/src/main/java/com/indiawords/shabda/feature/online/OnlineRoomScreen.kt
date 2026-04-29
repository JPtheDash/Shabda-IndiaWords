package com.indiawords.shabda.feature.online

import android.content.Intent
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.indiawords.shabda.engine.dictionary.SupportedLanguage

@Composable
fun OnlineRoomRoute(
    username: String,
    language: SupportedLanguage,
    boardSize: Int,
    initialRoomCode: String,
    onBack: () -> Unit,
    onStartMatch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var roomCode by remember(initialRoomCode) { mutableStateOf(initialRoomCode) }
    var joinCode by remember(initialRoomCode) { mutableStateOf(initialRoomCode) }
    var roomState by remember(initialRoomCode) { mutableStateOf<OnlineRoomState?>(null) }
    var message by remember(initialRoomCode) {
        mutableStateOf(
            if (initialRoomCode.isBlank()) "Create room or join code."
            else "Room ready.",
        )
    }

    DisposableEffect(roomCode) {
        val registration = if (roomCode.isNotBlank()) {
            OnlineRoomService.observeRoom(
                code = roomCode,
                onUpdate = { state ->
                    roomState = state
                    if (state?.phase == "playing") {
                        onStartMatch(roomCode)
                    }
                },
                onError = { error ->
                    message = error
                },
            )
        } else {
            null
        }

        onDispose {
            registration?.remove()
        }
    }

    OnlineRoomScreen(
        username = username,
        language = language,
        boardSize = boardSize,
        roomCode = roomCode,
        joinCode = joinCode,
        roomState = roomState,
        message = message,
        onJoinCodeChanged = { joinCode = it.uppercase() },
        onCreateRoom = {
            OnlineRoomService.createRoom(
                context = context,
                username = username,
                language = language,
                boardSize = boardSize,
                onSuccess = { code ->
                    roomCode = code
                    message = "Room created."
                },
                onError = { error ->
                    message = error
                },
            )
        },
        onJoinRoom = {
            OnlineRoomService.joinRoom(
                code = joinCode,
                username = username,
                onSuccess = {
                    roomCode = joinCode
                    message = "Joined room."
                },
                onError = { error ->
                    message = error
                },
            )
        },
        onCopyCode = {
            if (roomCode.isNotBlank()) {
                clipboard.setText(AnnotatedString(roomCode))
                message = "Code copied."
            }
        },
        onShareCode = {
            if (roomCode.isNotBlank()) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Join my ShAbDa match. Room code: $roomCode",
                    )
                }
                context.startActivity(
                    Intent.createChooser(shareIntent, "Share invite code")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        },
        onStartRoom = {
            OnlineRoomService.startMatch(
                code = roomCode,
                onSuccess = {
                    message = "Match starting."
                },
                onError = { error ->
                    message = error
                },
            )
        },
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
private fun OnlineRoomScreen(
    username: String,
    language: SupportedLanguage,
    boardSize: Int,
    roomCode: String,
    joinCode: String,
    roomState: OnlineRoomState?,
    message: String,
    onJoinCodeChanged: (String) -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onCopyCode: () -> Unit,
    onShareCode: () -> Unit,
    onStartRoom: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isHost = roomState?.hostName == username
    val statusText = roomState?.status?.ifBlank { message } ?: message

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(
                        androidx.compose.ui.graphics.Color(0xFF12070B),
                        androidx.compose.ui.graphics.Color(0xFF220B13),
                        androidx.compose.ui.graphics.Color(0xFF320D18),
                    ),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        OutlinedButton(
            onClick = onBack,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = androidx.compose.ui.graphics.Color(0xFFFFB1C5)),
        ) {
            Text("Back")
        }

        Spacer(modifier = Modifier.height(26.dp))

        Text(
            text = "Private Invite",
            style = MaterialTheme.typography.labelLarge,
            color = androidx.compose.ui.graphics.Color(0xFFFF8BAA),
            letterSpacing = 1.6.sp,
        )
        Text(
            text = "Bring your own rival",
            style = MaterialTheme.typography.displayMedium,
            color = androidx.compose.ui.graphics.Color(0xFFFFEFF4),
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            text = "${language.name.lowercase().replaceFirstChar(Char::titlecase)} • ${boardSize}x$boardSize • $username",
            style = MaterialTheme.typography.bodyLarge,
            color = androidx.compose.ui.graphics.Color(0xFFE8B7C5),
            modifier = Modifier.padding(top = 10.dp),
        )

        Spacer(modifier = Modifier.height(22.dp))

        if (roomCode.isBlank()) {
            InviteEntryPanel(
                joinCode = joinCode,
                onJoinCodeChanged = onJoinCodeChanged,
                onCreateRoom = onCreateRoom,
                onJoinRoom = onJoinRoom,
            )
        } else {
            ActiveInvitePanel(
                username = username,
                roomCode = roomCode,
                roomState = roomState,
                statusText = statusText,
                isHost = isHost == true,
                onCopyCode = onCopyCode,
                onShareCode = onShareCode,
                onStartRoom = onStartRoom,
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Surface(
            color = androidx.compose.ui.graphics.Color(0x331A0E16),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyLarge,
                color = androidx.compose.ui.graphics.Color(0xFFFFE0E9),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }
    }
}

@Composable
private fun InviteEntryPanel(
    joinCode: String,
    onJoinCodeChanged: (String) -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
) {
    Surface(
        color = androidx.compose.ui.graphics.Color(0xFF1A0E16),
        shape = RoundedCornerShape(34.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = androidx.compose.ui.graphics.Color(0x44FF4D7D),
                shape = RoundedCornerShape(34.dp),
            ),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(20.dp),
        ) {
            Text(
                text = "Create a glowing room or jump in with a code.",
                style = MaterialTheme.typography.titleMedium,
                color = androidx.compose.ui.graphics.Color(0xFFFFEFF4),
            )

            Button(
                onClick = onCreateRoom,
                colors = ButtonDefaults.buttonColors(
                    containerColor = androidx.compose.ui.graphics.Color(0xFFB3123F),
                    contentColor = androidx.compose.ui.graphics.Color(0xFFFFF4F6),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Create Private Room")
            }

            OutlinedTextField(
                value = joinCode,
                onValueChange = onJoinCodeChanged,
                singleLine = true,
                label = { Text("Room Code") },
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedButton(
                onClick = onJoinRoom,
                enabled = joinCode.length >= 6,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = androidx.compose.ui.graphics.Color(0xFFFFB1C5),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Join Private Room")
            }
        }
    }
}

@Composable
private fun ActiveInvitePanel(
    username: String,
    roomCode: String,
    roomState: OnlineRoomState?,
    statusText: String,
    isHost: Boolean,
    onCopyCode: () -> Unit,
    onShareCode: () -> Unit,
    onStartRoom: () -> Unit,
) {
    Surface(
        color = androidx.compose.ui.graphics.Color(0xFF1A0E16),
        shape = RoundedCornerShape(34.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = androidx.compose.ui.graphics.Color(0x44FF4D7D),
                shape = RoundedCornerShape(34.dp),
            ),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(20.dp),
        ) {
            Text(
                text = "Room Code",
                style = MaterialTheme.typography.labelLarge,
                color = androidx.compose.ui.graphics.Color(0xFFFF8BAA),
                letterSpacing = 1.4.sp,
            )
            Text(
                text = roomCode,
                style = MaterialTheme.typography.displayLarge,
                color = androidx.compose.ui.graphics.Color(0xFFFFF0F5),
                fontWeight = FontWeight.Bold,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                PlayerBadge(
                    label = roomState?.hostName ?: username,
                    subtitle = "Host",
                    modifier = Modifier.weight(1f),
                )
                PlayerBadge(
                    label = roomState?.guestName?.ifBlank { "Waiting..." } ?: "Waiting...",
                    subtitle = "Guest",
                    modifier = Modifier.weight(1f),
                )
            }

            Surface(
                color = androidx.compose.ui.graphics.Color(0xFF31111D),
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = androidx.compose.ui.graphics.Color(0xFFFFD8E4),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onCopyCode,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = androidx.compose.ui.graphics.Color(0xFFFFB1C5),
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Copy")
                }
                OutlinedButton(
                    onClick = onShareCode,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = androidx.compose.ui.graphics.Color(0xFFFFB1C5),
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Share")
                }
            }

            if (isHost && !roomState?.guestName.isNullOrBlank()) {
                Button(
                    onClick = onStartRoom,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = androidx.compose.ui.graphics.Color(0xFFB3123F),
                        contentColor = androidx.compose.ui.graphics.Color(0xFFFFF4F6),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Start Private Match")
                }
            }
        }
    }
}

@Composable
private fun PlayerBadge(
    label: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = androidx.compose.ui.graphics.Color(0xFF24111A),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .background(
                        color = androidx.compose.ui.graphics.Color(0xFFB3123F),
                        shape = CircleShape,
                    ),
            ) {
                Text(
                    text = label.take(1).uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = androidx.compose.ui.graphics.Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelLarge,
                color = androidx.compose.ui.graphics.Color(0xFFFF9BB4),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = androidx.compose.ui.graphics.Color(0xFFFFEFF4),
                textAlign = TextAlign.Center,
            )
        }
    }
}
