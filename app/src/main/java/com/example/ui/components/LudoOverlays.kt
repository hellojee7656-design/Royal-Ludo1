package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.AiDifficulty
import com.example.game.GameState
import com.example.game.MoveEvent
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassDeep
import com.example.ui.theme.BrassPrimary
import com.example.ui.theme.IvoryMuted
import com.example.ui.theme.IvoryText
import com.example.ui.theme.VelvetCard
import com.example.ui.theme.VelvetCardElevated
import com.example.ui.theme.VelvetDeep
import com.example.ui.theme.VelvetOutline
import com.example.ui.theme.VelvetSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoveHistorySheet(
    history: List<MoveEvent>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VelvetSurface,
        contentColor = IvoryText,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Move History",
                    style = MaterialTheme.typography.headlineLarge,
                    color = BrassBright,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_history_button"),
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close history", tint = IvoryMuted)
                }
            }
            Text(
                text = "${history.size} recorded moves",
                style = MaterialTheme.typography.bodyMedium,
                color = IvoryMuted,
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (history.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VelvetCard,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = BrassPrimary,
                            modifier = Modifier.size(32.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No moves yet — roll the die to begin!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = IvoryMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(history, key = { it.moveNumber }) { ev ->
                        HistoryEventCard(ev)
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryEventCard(ev: MoveEvent) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (ev.isCapture) VelvetCardElevated else VelvetCard,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                ev.isCapture -> BrassPrimary.copy(alpha = 0.7f)
                ev.isHomeEntry -> Color(0xFF34D399).copy(alpha = 0.6f)
                else -> VelvetOutline.copy(alpha = 0.45f)
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(ev.playerColor.baseColor),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = ev.diceValue.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "#${ev.moveNumber} • ${ev.summary}",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (ev.isAi) {
                        Icon(
                            Icons.Default.SmartToy,
                            contentDescription = "AI move",
                            tint = BrassPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Text(
                    text = ev.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryMuted,
                )
                if (!ev.aiReason.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BrassDeep.copy(alpha = 0.28f),
                    ) {
                        Text(
                            text = "Strategy • ${ev.aiReason}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassBright,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesSheet(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VelvetSurface,
        contentColor = IvoryText,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Royal Ludo Rules", style = MaterialTheme.typography.headlineLarge, color = BrassBright)
            RuleRow("Roll a 6 to Start", "Move a pawn from your home yard onto your colored start square when you roll a 6.")
            RuleRow("Bonus Turns", "Earn another roll whenever you roll a 6, capture an opponent pawn, or score a pawn into Home.")
            RuleRow("Safe Star Zones", "All 4 colored start squares and 4 brass star squares shield pawns from capture.")
            RuleRow("Capture Opponents", "Land on an opponent pawn on an unprotected tile to send it straight back to their yard.")
            RuleRow("Exact Home Finish", "Move all 4 pawns clockwise around the board and into your center triangle with exact rolls to win!")
            RuleRow("AI Difficulty", "Easy plays casually; Medium hunts captures & stars; Hard evaluates full-board threats, tempo, and enemy spawns.")
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("close_rules_button"),
                colors = ButtonDefaults.buttonColors(containerColor = BrassPrimary, contentColor = VelvetDeep),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Got It", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun RuleRow(title: String, body: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Icon(
            Icons.Default.Shield,
            contentDescription = null,
            tint = BrassPrimary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp),
        )
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = IvoryText)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = IvoryMuted)
        }
    }
}

@Composable
fun PauseGameDialog(
    gameState: GameState,
    soundEnabled: Boolean,
    currentAiDifficulty: AiDifficulty,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onNewGame: () -> Unit,
    onGoHome: () -> Unit,
    onToggleSound: () -> Unit,
    onSelectAiDifficulty: (AiDifficulty) -> Unit,
) {
    val hasAi = gameState.players.any { it.isAi }

    Dialog(onDismissRequest = onResume) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = VelvetSurface,
            border = BorderStroke(1.5.dp, BrassPrimary.copy(alpha = 0.7f)),
            tonalElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Game Paused", style = MaterialTheme.typography.headlineLarge, color = BrassBright)
                Text(
                    text = "Turn ${gameState.turnCount} • ${gameState.activePlayer.name}'s turn",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryMuted,
                )

                if (hasAi) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "AI Opponent Difficulty",
                        style = MaterialTheme.typography.labelLarge,
                        color = IvoryText,
                        modifier = Modifier.align(Alignment.Start),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AiDifficulty.entries.forEach { diff ->
                            val selected = currentAiDifficulty == diff
                            Surface(
                                onClick = { onSelectAiDifficulty(diff) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) BrassPrimary else VelvetCard,
                                border = BorderStroke(1.dp, if (selected) BrassBright else VelvetOutline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pause_ai_${diff.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = diff.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) VelvetDeep else IvoryText,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onResume,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pause_resume_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = BrassPrimary, contentColor = VelvetDeep),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Resume Game", style = MaterialTheme.typography.labelLarge)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_sound_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VelvetOutline),
                    ) {
                        Icon(
                            if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = null,
                            tint = BrassBright,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (soundEnabled) "SFX On" else "Muted", color = IvoryText)
                    }
                    OutlinedButton(
                        onClick = onRestart,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_restart_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VelvetOutline),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = IvoryText, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restart", color = IvoryText)
                    }
                }

                HorizontalDivider(color = VelvetOutline.copy(alpha = 0.45f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onNewGame,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_new_game_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VelvetOutline),
                    ) {
                        Text("New Setup", color = IvoryText)
                    }
                    OutlinedButton(
                        onClick = onGoHome,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_home_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VelvetOutline),
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null, tint = IvoryText, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Home", color = IvoryText)
                    }
                }
            }
        }
    }
}

@Composable
fun WinnerOverlayDialog(
    gameState: GameState,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit,
) {
    val rankedPlayers = gameState.finishOrder.mapNotNull { color ->
        gameState.players.firstOrNull { it.color == color }
    }
    val champion = rankedPlayers.firstOrNull() ?: gameState.activePlayer

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            ConfettiCelebrationOverlay(modifier = Modifier.height(520.dp))

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = VelvetSurface,
                border = BorderStroke(2.dp, BrassBright),
                tonalElevation = 14.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(listOf(BrassBright, BrassPrimary, BrassDeep))
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.EmojiEvents,
                            contentDescription = "Winner trophy",
                            tint = VelvetDeep,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Royal Victory!",
                        style = MaterialTheme.typography.displayMedium,
                        color = BrassBright,
                    )
                    Text(
                        text = "${champion.name} claims the crown",
                        style = MaterialTheme.typography.titleMedium,
                        color = champion.color.lightColor,
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    rankedPlayers.forEachIndexed { idx, p ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (idx == 0) VelvetCardElevated else VelvetCard,
                            border = BorderStroke(
                                1.dp,
                                if (idx == 0) BrassPrimary else VelvetOutline.copy(alpha = 0.5f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (idx == 0) BrassBright else IvoryMuted,
                                )
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(p.color.baseColor)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = p.name + if (p.isAi) " (${p.aiDifficulty.displayName})" else "",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IvoryText,
                                    )
                                    Text(
                                        text = "${p.finishedCount}/4 home • ${p.captures} captures • ${p.sixesRolled} sixes",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = IvoryMuted,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onPlayAgain,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("winner_play_again_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = BrassPrimary, contentColor = VelvetDeep),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Play Again", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onHome,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("winner_home_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, VelvetOutline),
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null, tint = IvoryText, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Return Home", color = IvoryText)
                    }
                }
            }
        }
    }
}
