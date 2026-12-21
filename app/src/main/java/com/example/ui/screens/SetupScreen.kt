package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.AiDifficulty
import com.example.game.GameMode
import com.example.game.GameRules
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassPrimary
import com.example.ui.theme.IvoryMuted
import com.example.ui.theme.IvoryText
import com.example.ui.theme.VelvetCard
import com.example.ui.theme.VelvetCardElevated
import com.example.ui.theme.VelvetDeep
import com.example.ui.theme.VelvetOutline
import com.example.ui.theme.VelvetSurface

@Composable
fun SetupScreen(
    mode: GameMode,
    playerCount: Int,
    seats: List<PlayerConfig>,
    rules: GameRules,
    onBack: () -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onSelectPlayerCount: (Int) -> Unit,
    onUpdateSeat: (PlayerColor, String, Boolean, AiDifficulty) -> Unit,
    onUpdateRules: ((GameRules) -> GameRules) -> Unit,
    onStartMatch: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(VelvetSurface, VelvetDeep))
            )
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
                        modifier = Modifier.testTag("setup_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = IvoryText)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text("Match Setup", style = MaterialTheme.typography.headlineLarge, color = BrassBright)
                        Text(mode.subtitle, style = MaterialTheme.typography.bodyMedium, color = IvoryMuted)
                    }
                }

                // Mode selector strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(GameMode.VS_AI, GameMode.LOCAL_PVP, GameMode.CUSTOM).forEach { m ->
                        val selected = m == mode
                        Surface(
                            onClick = { onSelectMode(m) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) BrassPrimary else VelvetCard,
                            border = BorderStroke(1.dp, if (selected) BrassBright else VelvetOutline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("setup_mode_${m.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = m.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) VelvetDeep else IvoryText,
                                )
                            }
                        }
                    }
                }

                // Player count selector
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VelvetCard,
                    border = BorderStroke(1.dp, VelvetOutline.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Number of Players", style = MaterialTheme.typography.titleMedium, color = IvoryText)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            listOf(2, 3, 4).forEach { count ->
                                val selected = count == playerCount
                                Surface(
                                    onClick = { onSelectPlayerCount(count) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) BrassPrimary else VelvetSurface,
                                    border = BorderStroke(1.dp, if (selected) BrassBright else VelvetOutline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("setup_players_$count"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$count Players",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) VelvetDeep else IvoryText,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Seat cards with customizable name, Human/AI toggle & per-seat AI Difficulty
                Text("Seats & AI Difficulty", style = MaterialTheme.typography.titleMedium, color = BrassBright)
                seats.forEach { seat ->
                    SeatConfigCard(
                        seat = seat,
                        onUpdate = { name, isAi, diff -> onUpdateSeat(seat.color, name, isAi, diff) },
                    )
                }

                // Optional classic rule toggles
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VelvetCard,
                    border = BorderStroke(1.dp, VelvetOutline.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("House Rules", style = MaterialTheme.typography.titleMedium, color = IvoryText)
                        RuleToggleRow(
                            title = "Forfeit on Triple 6",
                            subtitle = "Rolling three 6s in a row skips your turn",
                            checked = rules.forfeitOnTripleSix,
                            onCheckedChange = { c -> onUpdateRules { it.copy(forfeitOnTripleSix = c) } },
                        )
                        RuleToggleRow(
                            title = "AI Strategy Hints",
                            subtitle = "Show AI move reasoning in board HUD & history",
                            checked = rules.showAiReasoning,
                            onCheckedChange = { c -> onUpdateRules { it.copy(showAiReasoning = c) } },
                        )
                        RuleToggleRow(
                            title = "Auto-Move Single Pawn",
                            subtitle = "Automatically play when only one pawn can move",
                            checked = rules.autoMoveSingleOption,
                            onCheckedChange = { c -> onUpdateRules { it.copy(autoMoveSingleOption = c) } },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // Bottom Start Match bar
            Surface(
                color = VelvetSurface.copy(alpha = 0.96f),
                tonalElevation = 8.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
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
                            .testTag("setup_start_match_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrassPrimary,
                            contentColor = VelvetDeep,
                        ),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Start Match", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun SeatConfigCard(
    seat: PlayerConfig,
    onUpdate: (String, Boolean, AiDifficulty) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (seat.isAi) VelvetCard else VelvetCardElevated,
        border = BorderStroke(1.dp, seat.color.baseColor.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(seat.color.baseColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (seat.isAi) Icons.Default.SmartToy else Icons.Default.Person,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }

                OutlinedTextField(
                    value = seat.name,
                    onValueChange = { onUpdate(it, seat.isAi, seat.aiDifficulty) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = IvoryText),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrassPrimary,
                        unfocusedBorderColor = VelvetOutline,
                        cursorColor = BrassBright,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("seat_name_${seat.color.name.lowercase()}"),
                )

                Surface(
                    onClick = { onUpdate(seat.name, !seat.isAi, seat.aiDifficulty) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (seat.isAi) BrassPrimary.copy(alpha = 0.22f) else seat.color.baseColor.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, if (seat.isAi) BrassPrimary else seat.color.lightColor),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("seat_toggle_${seat.color.name.lowercase()}"),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (seat.isAi) "AI Bot" else "Human",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (seat.isAi) BrassBright else IvoryText,
                        )
                    }
                }
            }

            if (seat.isAi) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AiDifficulty.entries.forEach { diff ->
                        val selected = seat.aiDifficulty == diff
                        Surface(
                            onClick = { onUpdate(seat.name, true, diff) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) BrassPrimary else VelvetSurface,
                            border = BorderStroke(1.dp, if (selected) BrassBright else VelvetOutline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("seat_diff_${seat.color.name.lowercase()}_${diff.name.lowercase()}"),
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
        }
    }
}

@Composable
private fun RuleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = IvoryText)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = IvoryMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VelvetDeep,
                checkedTrackColor = BrassPrimary,
                uncheckedThumbColor = IvoryMuted,
                uncheckedTrackColor = VelvetSurface,
            ),
        )
    }
}
