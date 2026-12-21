package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.AiDifficulty
import com.example.game.GameMode
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassDeep
import com.example.ui.theme.BrassPrimary
import com.example.ui.theme.IvoryMuted
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LudoBlueBase
import com.example.ui.theme.LudoGreenBase
import com.example.ui.theme.LudoRedBase
import com.example.ui.theme.LudoYellowBase
import com.example.ui.theme.VelvetCard
import com.example.ui.theme.VelvetDeep
import com.example.ui.theme.VelvetOutline

@Composable
fun HomeScreen(
    selectedAiDifficulty: AiDifficulty,
    soundEnabled: Boolean,
    hasActiveMatch: Boolean,
    onSelectAiDifficulty: (AiDifficulty) -> Unit,
    onQuickPlay: (AiDifficulty, Int) -> Unit,
    onResumeMatch: () -> Unit,
    onOpenSetup: (GameMode) -> Unit,
    onOpenLobby: () -> Unit,
    onOpenRules: () -> Unit,
    onToggleSound: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "home_crest")
    val crestFloat by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "crest_float",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed luxury royal backdrop
        Image(
            painter = painterResource(id = R.drawable.img_home_royal_1797707648605),
            contentDescription = "Royal emerald tabletop background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            VelvetDeep.copy(alpha = 0.25f),
                            VelvetDeep.copy(alpha = 0.45f),
                            VelvetDeep.copy(alpha = 0.85f),
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top utility actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = VelvetCard.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, BrassPrimary.copy(alpha = 0.5f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.Casino, contentDescription = null, tint = BrassBright, modifier = Modifier.size(16.dp))
                            Text("CLASSIC EDITION", style = MaterialTheme.typography.labelSmall, color = BrassBright)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onOpenRules,
                            modifier = Modifier.testTag("home_rules_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = "Open rules",
                                tint = IvoryText,
                            )
                        }
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("home_sound_button"),
                        ) {
                            Icon(
                                if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                contentDescription = "Toggle sound",
                                tint = BrassBright,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Floating royal pawn emblem crest
                Box(
                    modifier = Modifier
                        .graphicsLayer { translationY = crestFloat.dp.toPx() },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy((-8).dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        JewelPip(LudoRedBase, 34.dp)
                        JewelPip(LudoGreenBase, 42.dp)
                        JewelPip(LudoYellowBase, 42.dp)
                        JewelPip(LudoBlueBase, 34.dp)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "ROYAL LUDO",
                    style = MaterialTheme.typography.displayLarge,
                    color = BrassBright,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Timeless tabletop strategy with intelligent AI",
                    style = MaterialTheme.typography.bodyLarge,
                    color = IvoryMuted,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Resume active match banner if paused in background
                if (hasActiveMatch) {
                    Surface(
                        onClick = onResumeMatch,
                        shape = RoundedCornerShape(18.dp),
                        color = VelvetCard.copy(alpha = 0.92f),
                        border = BorderStroke(1.5.dp, BrassBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .testTag("resume_match_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("Continue Match", style = MaterialTheme.typography.titleMedium, color = BrassBright)
                                Text("Pick up right where you paused", style = MaterialTheme.typography.bodyMedium, color = IvoryMuted)
                            }
                            Icon(Icons.Default.PlayArrow, contentDescription = "Resume", tint = BrassBright, modifier = Modifier.size(28.dp))
                        }
                    }
                }

                // AI Difficulty quick selector
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = VelvetCard.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, VelvetOutline.copy(alpha = 0.8f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Default.SmartToy, contentDescription = null, tint = BrassPrimary, modifier = Modifier.size(18.dp))
                                Text("AI Opponent Level", style = MaterialTheme.typography.titleMedium, color = IvoryText)
                            }
                            Text(
                                text = selectedAiDifficulty.badge.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassBright,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AiDifficulty.entries.forEach { diff ->
                                val selected = diff == selectedAiDifficulty
                                Surface(
                                    onClick = { onSelectAiDifficulty(diff) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) BrassPrimary else VelvetDeep.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, if (selected) BrassBright else VelvetOutline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("home_ai_${diff.name.lowercase()}"),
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

                        Text(
                            text = selectedAiDifficulty.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryMuted,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Primary Hero Play CTA
                Button(
                    onClick = { onQuickPlay(selectedAiDifficulty, 4) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("quick_play_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrassPrimary,
                        contentColor = VelvetDeep,
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Quick Play vs ${selectedAiDifficulty.displayName} AI",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2x2 Mode Cards Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ModeTileCard(
                        title = "Vs Computer",
                        subtitle = "2, 3 or 4 players",
                        icon = Icons.Default.SmartToy,
                        accent = LudoRedBase,
                        testTag = "mode_vs_ai_card",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenSetup(GameMode.VS_AI) },
                    )
                    ModeTileCard(
                        title = "Pass & Play",
                        subtitle = "Friends on 1 phone",
                        icon = Icons.Default.Groups,
                        accent = LudoGreenBase,
                        testTag = "mode_pass_play_card",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenSetup(GameMode.LOCAL_PVP) },
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ModeTileCard(
                        title = "Custom Mix",
                        subtitle = "Tune each seat",
                        icon = Icons.Default.Tune,
                        accent = LudoYellowBase,
                        testTag = "mode_custom_card",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenSetup(GameMode.CUSTOM) },
                    )
                    ModeTileCard(
                        title = "Room Lobby",
                        subtitle = "Create or join code",
                        icon = Icons.Default.MeetingRoom,
                        accent = LudoBlueBase,
                        testTag = "mode_lobby_card",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenLobby,
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun JewelPip(color: Color, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.85f), color, VelvetDeep.copy(alpha = 0.7f)),
                )
            )
            .padding(2.dp)
            .background(Color.Transparent, CircleShape)
    )
}

@Composable
private fun ModeTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(112.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = VelvetCard.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        tonalElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = IvoryMuted)
            }
        }
    }
}
