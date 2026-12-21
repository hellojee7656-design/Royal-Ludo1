package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.PlayerState
import com.example.game.TurnPhase
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassPrimary
import com.example.ui.theme.IvoryMuted
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LudoBlueBase
import com.example.ui.theme.LudoGreenBase
import com.example.ui.theme.LudoRedBase
import com.example.ui.theme.LudoYellowBase
import com.example.ui.theme.VelvetCard
import com.example.ui.theme.VelvetCardElevated
import com.example.ui.theme.VelvetOutline
import kotlin.math.sin
import kotlin.random.Random

/**
 * Player seat pod anchored around the Ludo board (top pair / bottom pair).
 * Displays avatar, name, AI difficulty badge, 0..4 home progress pips, and houses the active 3D Die!
 */
@Composable
fun PlayerSeatPod(
    player: PlayerState,
    isActive: Boolean,
    turnPhase: TurnPhase,
    displayDiceFace: Int,
    isRollingAnim: Boolean,
    alignEnd: Boolean,
    modifier: Modifier = Modifier,
    onRollDice: () -> Unit,
) {
    val borderColor by animateColorAsState(
        targetValue = if (isActive) BrassBright else VelvetOutline.copy(alpha = 0.6f),
        animationSpec = tween(220),
        label = "pod_border",
    )
    val bgColor by animateColorAsState(
        targetValue = if (isActive) VelvetCardElevated else VelvetCard.copy(alpha = 0.86f),
        animationSpec = tween(220),
        label = "pod_bg",
    )

    val canRoll = isActive && !player.isAi && turnPhase == TurnPhase.AWAITING_ROLL && !isRollingAnim

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(if (isActive) 2.dp else 1.dp, borderColor),
        tonalElevation = if (isActive) 6.dp else 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (alignEnd) {
                if (isActive) {
                    LudoDiceView(
                        face = displayDiceFace,
                        accentColor = player.color.baseColor,
                        isRolling = isRollingAnim,
                        isInteractive = canRoll,
                        size = 44.dp,
                        testTag = "dice_${player.color.name.lowercase()}",
                        onClick = onRollDice,
                    )
                }
                PodIdentityColumn(
                    player = player,
                    isActive = isActive,
                    alignEnd = true,
                    modifier = Modifier.weight(1f),
                )
                PlayerAvatarBadge(player = player, isActive = isActive)
            } else {
                PlayerAvatarBadge(player = player, isActive = isActive)
                PodIdentityColumn(
                    player = player,
                    isActive = isActive,
                    alignEnd = false,
                    modifier = Modifier.weight(1f),
                )
                if (isActive) {
                    LudoDiceView(
                        face = displayDiceFace,
                        accentColor = player.color.baseColor,
                        isRolling = isRollingAnim,
                        isInteractive = canRoll,
                        size = 44.dp,
                        testTag = "dice_${player.color.name.lowercase()}",
                        onClick = onRollDice,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerAvatarBadge(player: PlayerState, isActive: Boolean) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(player.color.baseColor)
            .border(
                width = if (isActive) 2.5.dp else 1.5.dp,
                color = if (isActive) BrassBright else Color.White.copy(alpha = 0.7f),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = when {
                player.rank == 1 -> Icons.Default.EmojiEvents
                player.isAi -> Icons.Default.SmartToy
                else -> Icons.Default.Person
            },
            contentDescription = if (player.isAi) "AI opponent" else "Human player",
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun PodIdentityColumn(
    player: PlayerState,
    isActive: Boolean,
    alignEnd: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
    ) {
        Text(
            text = player.name,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = if (isActive) IvoryText else IvoryText.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (alignEnd && player.isAi) {
                Text(
                    text = player.aiDifficulty.displayName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = BrassPrimary,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.width(2.dp))
            }
            repeat(4) { idx ->
                val done = idx < player.finishedCount
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (done) BrassBright else player.color.baseColor.copy(alpha = 0.35f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (done) Color.White else player.color.lightColor.copy(alpha = 0.6f),
                            shape = CircleShape,
                        )
                )
            }
            if (!alignEnd && player.isAi) {
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = player.aiDifficulty.displayName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = BrassPrimary,
                    maxLines = 1,
                )
            }
            if (player.rank != null) {
                Text(
                    text = "#${player.rank}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = BrassBright,
                )
            }
        }
        if (player.captures > 0) {
            Text(
                text = "${player.captures} captured",
                style = MaterialTheme.typography.labelMedium,
                color = IvoryMuted,
                maxLines = 1,
            )
        }
    }
}

private data class ConfettiPiece(
    val xFraction: Float,
    val startYOffset: Float,
    val speed: Float,
    val swayFreq: Float,
    val swayAmp: Float,
    val widthPx: Float,
    val heightPx: Float,
    val color: Color,
    val baseRotation: Float,
)

/** Full-screen shimmering confetti overlay for the Royal Victory celebration. */
@Composable
fun ConfettiCelebrationOverlay(modifier: Modifier = Modifier) {
    val palette = listOf(BrassBright, BrassPrimary, LudoRedBase, LudoGreenBase, LudoYellowBase, LudoBlueBase, Color.White)
    val pieces = remember {
        val rnd = Random(42)
        List(72) {
            ConfettiPiece(
                xFraction = rnd.nextFloat(),
                startYOffset = rnd.nextFloat(),
                speed = 0.55f + rnd.nextFloat() * 0.65f,
                swayFreq = 2f + rnd.nextFloat() * 4f,
                swayAmp = 14f + rnd.nextFloat() * 24f,
                widthPx = 9f + rnd.nextFloat() * 10f,
                heightPx = 5f + rnd.nextFloat() * 8f,
                color = palette[rnd.nextInt(palette.size)],
                baseRotation = rnd.nextFloat() * 360f,
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "confetti")
    val tick by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "confetti_tick",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        for (p in pieces) {
            val yProgress = (p.startYOffset + tick * p.speed) % 1.15f - 0.08f
            val x = p.xFraction * size.width + sin(tick * p.swayFreq * Math.PI * 2).toFloat() * p.swayAmp
            val y = yProgress * size.height
            rotate(degrees = p.baseRotation + tick * 540f, pivot = Offset(x, y)) {
                drawRect(
                    color = p.color.copy(alpha = 0.9f),
                    topLeft = Offset(x - p.widthPx / 2f, y - p.heightPx / 2f),
                    size = Size(p.widthPx, p.heightPx),
                )
            }
        }
    }
}
