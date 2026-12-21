package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.AiDifficulty
import com.example.game.GameState
import com.example.game.PlayerColor
import com.example.game.PlayerState
import com.example.game.TurnPhase
import com.example.ui.components.LudoBoardCanvas
import com.example.ui.components.MoveHistorySheet
import com.example.ui.components.PauseGameDialog
import com.example.ui.components.PlayerSeatPod
import com.example.ui.components.WinnerOverlayDialog
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassDeep
import com.example.ui.theme.BrassPrimary
import com.example.ui.theme.IvoryMuted
import com.example.ui.theme.IvoryText
import com.example.ui.theme.VelvetCard
import com.example.ui.theme.VelvetDeep
import com.example.ui.theme.VelvetOutline
import com.example.viewmodel.CaptureBurst
import com.example.viewmodel.TokenVisualAnim

@Composable
fun GameScreen(
    gameState: GameState,
    displayDiceFace: Int,
    isRollingAnim: Boolean,
    tokenAnims: Map<Pair<PlayerColor, Int>, TokenVisualAnim>,
    captureBurst: CaptureBurst?,
    soundEnabled: Boolean,
    showHistorySheet: Boolean,
    toastMessage: String?,
    currentAiDifficulty: AiDifficulty,
    onRollDice: () -> Unit,
    onSelectToken: (PlayerColor, Int) -> Unit,
    onToggleSound: () -> Unit,
    onSetHistoryVisible: (Boolean) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onNewGame: () -> Unit,
    onGoHome: () -> Unit,
    onSelectAiDifficulty: (AiDifficulty) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val rollWithHaptic = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onRollDice()
    }
    val selectWithHaptic: (PlayerColor, Int) -> Unit = { c, id ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onSelectToken(c, id)
    }

    val byColor = gameState.players.associateBy { it.color }
    val greenPlayer = byColor[PlayerColor.GREEN]
    val yellowPlayer = byColor[PlayerColor.YELLOW]
    val redPlayer = byColor[PlayerColor.RED]
    val bluePlayer = byColor[PlayerColor.BLUE]
    val active = gameState.activePlayer

    Box(modifier = Modifier.fillMaxSize()) {
        // Dark emerald velvet tabletop texture
        Image(
            painter = painterResource(id = R.drawable.img_table_bg_1797707628883),
            contentDescription = "Dark emerald velvet tabletop",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            VelvetDeep.copy(alpha = 0.55f),
                            VelvetDeep.copy(alpha = 0.15f),
                            VelvetDeep.copy(alpha = 0.65f),
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .weight(1f),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // 1. Compact Top Game HUD
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onPause,
                            modifier = Modifier.testTag("game_pause_button"),
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = "Pause game", tint = IvoryText)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = VelvetCard.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, VelvetOutline),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = gameState.config.roomCode?.let { "ROOM $it" } ?: "TURN ${gameState.turnCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrassBright,
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onSetHistoryVisible(true) },
                            modifier = Modifier.testTag("game_history_button"),
                        ) {
                            Icon(Icons.Default.History, contentDescription = "Move history", tint = IvoryText)
                        }
                        IconButton(
                            onClick = onRestart,
                            modifier = Modifier.testTag("game_restart_button"),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Restart match", tint = IvoryText)
                        }
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("game_sound_button"),
                        ) {
                            Icon(
                                if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                contentDescription = "Toggle sound",
                                tint = BrassBright,
                            )
                        }
                    }
                }

                // 2. Top Player Pods (Green top-left, Yellow top-right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SeatSlotOrEmpty(
                        player = greenPlayer,
                        activeColor = active.color,
                        turnPhase = gameState.turnPhase,
                        displayDiceFace = displayDiceFace,
                        isRollingAnim = isRollingAnim,
                        alignEnd = false,
                        modifier = Modifier.weight(1f),
                        onRollDice = rollWithHaptic,
                    )
                    SeatSlotOrEmpty(
                        player = yellowPlayer,
                        activeColor = active.color,
                        turnPhase = gameState.turnPhase,
                        displayDiceFace = displayDiceFace,
                        isRollingAnim = isRollingAnim,
                        alignEnd = true,
                        modifier = Modifier.weight(1f),
                        onRollDice = rollWithHaptic,
                    )
                }

                // 3. Active Turn & AI Insight Strip
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = VelvetCard.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, active.color.baseColor.copy(alpha = 0.7f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(active.color.baseColor)
                            )
                            Text(
                                text = gameState.statusBanner,
                                style = MaterialTheme.typography.labelLarge,
                                color = IvoryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (gameState.config.rules.showAiReasoning && !gameState.lastAiInsight.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BrassDeep.copy(alpha = 0.36f),
                            border = BorderStroke(1.dp, BrassPrimary.copy(alpha = 0.55f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Default.Psychology, contentDescription = null, tint = BrassBright, modifier = Modifier.size(14.dp))
                                Text(
                                    text = gameState.lastAiInsight,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrassBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // 4. Centered 3D Ludo Board Canvas
                LudoBoardCanvas(
                    gameState = gameState,
                    tokenAnims = tokenAnims,
                    captureBurst = captureBurst,
                    modifier = Modifier.fillMaxWidth(),
                    onTokenTapped = selectWithHaptic,
                )

                // 5. Bottom Player Pods (Red bottom-left, Blue bottom-right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SeatSlotOrEmpty(
                        player = redPlayer,
                        activeColor = active.color,
                        turnPhase = gameState.turnPhase,
                        displayDiceFace = displayDiceFace,
                        isRollingAnim = isRollingAnim,
                        alignEnd = false,
                        modifier = Modifier.weight(1f),
                        onRollDice = rollWithHaptic,
                    )
                    SeatSlotOrEmpty(
                        player = bluePlayer,
                        activeColor = active.color,
                        turnPhase = gameState.turnPhase,
                        displayDiceFace = displayDiceFace,
                        isRollingAnim = isRollingAnim,
                        alignEnd = true,
                        modifier = Modifier.weight(1f),
                        onRollDice = rollWithHaptic,
                    )
                }

                // 6. Big comfortable bottom Roll button when it's a human's turn to roll
                val canHumanRoll = !active.isAi &&
                    gameState.turnPhase == TurnPhase.AWAITING_ROLL &&
                    !isRollingAnim &&
                    !gameState.isGameOver

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .padding(bottom = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (canHumanRoll) {
                        Button(
                            onClick = rollWithHaptic,
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(48.dp)
                                .testTag("primary_roll_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrassPrimary,
                                contentColor = VelvetDeep,
                            ),
                        ) {
                            Text(
                                text = "ROLL DIE (${active.name.uppercase()})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    } else if (!gameState.isGameOver && gameState.turnPhase == TurnPhase.AWAITING_MOVE && !active.isAi) {
                        Text(
                            text = "Tap any glowing pawn to move +${gameState.diceValue ?: ""}",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrassBright,
                        )
                    } else if (!gameState.isGameOver && active.isAi) {
                        Text(
                            text = "${active.name} (${active.aiDifficulty.displayName} AI) playing…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryMuted,
                        )
                    }
                }
            }
        }

        // Floating animated event toast (Capture / Home / Triple-6)
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 56.dp, start = 20.dp, end = 20.dp),
        ) {
            if (toastMessage != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BrassPrimary,
                    tonalElevation = 8.dp,
                ) {
                    Text(
                        text = toastMessage,
                        style = MaterialTheme.typography.labelLarge,
                        color = VelvetDeep,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }

        // Overlays & Sheets
        if (showHistorySheet) {
            MoveHistorySheet(
                history = gameState.history,
                onDismiss = { onSetHistoryVisible(false) },
            )
        }

        if (gameState.isPaused && !gameState.isGameOver) {
            PauseGameDialog(
                gameState = gameState,
                soundEnabled = soundEnabled,
                currentAiDifficulty = currentAiDifficulty,
                onResume = onResume,
                onRestart = onRestart,
                onNewGame = onNewGame,
                onGoHome = onGoHome,
                onToggleSound = onToggleSound,
                onSelectAiDifficulty = onSelectAiDifficulty,
            )
        }

        if (gameState.isGameOver) {
            WinnerOverlayDialog(
                gameState = gameState,
                onPlayAgain = onRestart,
                onHome = onGoHome,
            )
        }
    }
}

@Composable
private fun SeatSlotOrEmpty(
    player: PlayerState?,
    activeColor: PlayerColor,
    turnPhase: TurnPhase,
    displayDiceFace: Int,
    isRollingAnim: Boolean,
    alignEnd: Boolean,
    modifier: Modifier = Modifier,
    onRollDice: () -> Unit,
) {
    if (player != null) {
        PlayerSeatPod(
            player = player,
            isActive = player.color == activeColor,
            turnPhase = turnPhase,
            displayDiceFace = displayDiceFace,
            isRollingAnim = isRollingAnim,
            alignEnd = alignEnd,
            modifier = modifier,
            onRollDice = onRollDice,
        )
    } else {
        Spacer(modifier = modifier.height(54.dp))
    }
}
