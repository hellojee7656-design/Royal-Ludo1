package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AiDifficulty
import com.example.game.PlayerColor
import com.example.multiplayer.LocalRoomLobbyRepository
import com.example.multiplayer.RoomInfo
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassDeep
import com.example.ui.theme.BrassPrimary
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.InfoSky
import com.example.ui.theme.IvoryMuted
import com.example.ui.theme.IvoryText
import com.example.ui.theme.VelvetCard
import com.example.ui.theme.VelvetCardElevated
import com.example.ui.theme.VelvetDeep
import com.example.ui.theme.VelvetOutline
import com.example.ui.theme.VelvetSurface

@Composable
fun RoomLobbyScreen(
    activeRoom: RoomInfo?,
    lobbyError: String?,
    onBack: () -> Unit,
    onCreateRoom: (hostName: String, maxPlayers: Int) -> Unit,
    onJoinRoom: (code: String, playerName: String) -> Unit,
    onUpdateSeat: (PlayerColor, Boolean, AiDifficulty, String) -> Unit,
    onUpdatePlayerCount: (Int) -> Unit,
    onLeaveRoom: () -> Unit,
    onStartMatch: () -> Unit,
) {
    val context = LocalContext.current
    var hostName by remember { mutableStateOf("Host") }
    var selectedPlayers by remember { mutableIntStateOf(4) }
    var joinCode by remember { mutableStateOf("") }
    var joinName by remember { mutableStateOf("Player") }
    var copiedNotice by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(VelvetSurface, VelvetDeep)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("lobby_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = IvoryText)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text("Room Lobby", style = MaterialTheme.typography.headlineLarge, color = BrassBright)
                        Text("Multiplayer-ready room architecture", style = MaterialTheme.typography.bodyMedium, color = IvoryMuted)
                    }
                }

                // Clear status badge explaining transport architecture honestly
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InfoSky.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, InfoSky.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Default.MeetingRoom, contentDescription = null, tint = InfoSky, modifier = Modifier.size(20.dp))
                        Text(
                            text = activeRoom?.transportLabel
                                ?: "Local Lobby Mode • Cloud Relay Ready. Create or join a room code to play locally with friends or AI seats.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryText,
                        )
                    }
                }

                if (activeRoom == null) {
                    // Create Room Card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = VelvetCard,
                        border = BorderStroke(1.dp, BrassPrimary.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text("Create a Room", style = MaterialTheme.typography.titleLarge, color = BrassBright)
                            OutlinedTextField(
                                value = hostName,
                                onValueChange = { hostName = it.take(14) },
                                label = { Text("Your Name") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrassPrimary,
                                    unfocusedBorderColor = VelvetOutline,
                                    focusedLabelColor = BrassBright,
                                    unfocusedLabelColor = IvoryMuted,
                                    focusedTextColor = IvoryText,
                                    unfocusedTextColor = IvoryText,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("create_room_name_input"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(2, 3, 4).forEach { count ->
                                    val selected = count == selectedPlayers
                                    Surface(
                                        onClick = { selectedPlayers = count },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) BrassPrimary else VelvetSurface,
                                        border = BorderStroke(1.dp, if (selected) BrassBright else VelvetOutline),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "$count Seats",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) VelvetDeep else IvoryText,
                                            )
                                        }
                                    }
                                }
                            }
                            Button(
                                onClick = { onCreateRoom(hostName, selectedPlayers) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("create_room_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrassPrimary, contentColor = VelvetDeep),
                            ) {
                                Icon(Icons.Default.AddCircleOutline, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Create Room", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    // Join Room Card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = VelvetCard,
                        border = BorderStroke(1.dp, VelvetOutline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text("Join with Code", style = MaterialTheme.typography.titleLarge, color = IvoryText)
                            OutlinedTextField(
                                value = joinCode,
                                onValueChange = { joinCode = LocalRoomLobbyRepository.normalizeCode(it) },
                                label = { Text("6-Character Room Code") },
                                placeholder = { Text("e.g. R7K4M9") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrassPrimary,
                                    unfocusedBorderColor = VelvetOutline,
                                    focusedLabelColor = BrassBright,
                                    unfocusedLabelColor = IvoryMuted,
                                    focusedTextColor = IvoryText,
                                    unfocusedTextColor = IvoryText,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("join_room_code_input"),
                            )
                            OutlinedTextField(
                                value = joinName,
                                onValueChange = { joinName = it.take(14) },
                                label = { Text("Display Name") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrassPrimary,
                                    unfocusedBorderColor = VelvetOutline,
                                    focusedLabelColor = BrassBright,
                                    unfocusedLabelColor = IvoryMuted,
                                    focusedTextColor = IvoryText,
                                    unfocusedTextColor = IvoryText,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (lobbyError != null) {
                                Text(lobbyError, style = MaterialTheme.typography.bodyMedium, color = DangerCoral)
                            }
                            OutlinedButton(
                                onClick = { onJoinRoom(joinCode, joinName) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("join_room_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, BrassPrimary),
                            ) {
                                Icon(Icons.Default.MeetingRoom, contentDescription = null, tint = BrassBright)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Join Room", color = BrassBright, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                } else {
                    // Active Room Code Display
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = VelvetCardElevated,
                        border = BorderStroke(1.5.dp, BrassBright),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("ROOM CODE", style = MaterialTheme.typography.labelMedium, color = IvoryMuted)
                            Text(
                                text = activeRoom.code,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    letterSpacing = 6.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = BrassBright,
                                modifier = Modifier.testTag("active_room_code_text"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Royal Ludo Room", activeRoom.code))
                                        copiedNotice = true
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("copy_room_code_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, VelvetOutline),
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = IvoryText, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (copiedNotice) "Copied!" else "Copy", color = IvoryText)
                                }
                                Button(
                                    onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "Join my Royal Ludo match! Room code: ${activeRoom.code}")
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share Room Code"))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("share_room_code_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrassDeep, contentColor = IvoryText),
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share")
                                }
                            }
                        }
                    }

                    // Seat capacity
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(2, 3, 4).forEach { count ->
                            val selected = count == activeRoom.maxPlayers
                            Surface(
                                onClick = { onUpdatePlayerCount(count) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) BrassPrimary else VelvetCard,
                                border = BorderStroke(1.dp, if (selected) BrassBright else VelvetOutline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("$count Players", style = MaterialTheme.typography.labelLarge, color = if (selected) VelvetDeep else IvoryText)
                                }
                            }
                        }
                    }

                    // Room seats
                    activeRoom.participants.forEach { p ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = VelvetCard,
                            border = BorderStroke(1.dp, p.color.baseColor.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(p.color.baseColor),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        if (p.isAi) Icons.Default.SmartToy else Icons.Default.Person,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = p.displayName + if (p.isHost) " (Host)" else "",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IvoryText,
                                    )
                                    Text(
                                        text = if (p.isAi) "AI Bot • ${p.aiDifficulty.displayName}" else "Local Player • Ready",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (p.isAi) BrassPrimary else IvoryMuted,
                                    )
                                }
                                Surface(
                                    onClick = {
                                        val nextAi = !p.isAi
                                        onUpdateSeat(p.color, nextAi, p.aiDifficulty, p.displayName)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = VelvetSurface,
                                    border = BorderStroke(1.dp, VelvetOutline),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                        Text(if (p.isAi) "Set Human" else "Set AI", style = MaterialTheme.typography.labelMedium, color = IvoryText)
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onLeaveRoom,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("leave_room_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Default.Logout, contentDescription = null, tint = DangerCoral, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Leave Room", color = DangerCoral)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (activeRoom != null) {
                Surface(color = VelvetSurface.copy(alpha = 0.96f), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Button(
                            onClick = onStartMatch,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                                .height(54.dp)
                                .testTag("lobby_start_match_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrassPrimary, contentColor = VelvetDeep),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Launch Room Match", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }
}
