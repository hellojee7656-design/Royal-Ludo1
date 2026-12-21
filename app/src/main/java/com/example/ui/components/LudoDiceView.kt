package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassDeep
import com.example.ui.theme.LudoRedBase

/**
 * Tactile 3D-style beveled ivory die with tumbling animation, shadow depth,
 * and recessed glossy pips (crimson pip on face 1).
 */
@Composable
fun LudoDiceView(
    face: Int,
    accentColor: Color,
    isRolling: Boolean,
    isInteractive: Boolean,
    size: Dp = 56.dp,
    testTag: String = "dice_button",
    onClick: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "dice_idle")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "dice_spin",
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 780, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dice_pulse",
    )
    val scale by animateFloatAsState(
        targetValue = when {
            isRolling -> 1.12f
            isInteractive -> 1.0f + pulse * 0.055f
            else -> 0.94f
        },
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "dice_scale",
    )
    val rotZ = if (isRolling) spinAngle else if (isInteractive) (pulse - 0.5f) * 5f else 0f
    val rotX = if (isRolling) (spinAngle * 1.4f) % 40f - 20f else 0f

    val safeFace = face.coerceIn(1, 6)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(size + 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .semantics {
                contentDescription = if (isInteractive) "Roll die, currently showing $safeFace" else "Die showing $safeFace"
            }
            .testTag(testTag)
            .clickable(
                enabled = isInteractive,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = BrassBright),
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = rotZ
                    rotationX = rotX
                    cameraDistance = 12f * density
                }
        ) {
            val w = this.size.width
            val h = this.size.height
            val pad = w * 0.08f
            val bodySize = w - pad * 2f
            val corner = CornerRadius(w * 0.22f, w * 0.22f)

            // Active pulsing halo ring
            if (isInteractive && !isRolling) {
                drawRoundRect(
                    color = BrassBright.copy(alpha = 0.30f + pulse * 0.45f),
                    topLeft = Offset(pad * 0.2f, pad * 0.2f),
                    size = Size(w - pad * 0.4f, h - pad * 0.4f),
                    cornerRadius = CornerRadius(w * 0.26f, w * 0.26f),
                    style = Stroke(width = w * 0.055f),
                )
            }

            // Soft drop shadow
            drawRoundRect(
                color = Color.Black.copy(alpha = if (isRolling) 0.30f else 0.45f),
                topLeft = Offset(pad + w * 0.02f, pad + w * (if (isRolling) 0.09f else 0.06f)),
                size = Size(bodySize, bodySize),
                cornerRadius = corner,
            )

            // 3D beveled side rim
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFD6CBB3), Color(0xFF9F9178)),
                ),
                topLeft = Offset(pad, pad + w * 0.03f),
                size = Size(bodySize, bodySize),
                cornerRadius = corner,
            )

            // Top ivory face gradient
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFFDF7), Color(0xFFF3ECDA), Color(0xFFE0D5BC)),
                    start = Offset(pad, pad),
                    end = Offset(pad + bodySize, pad + bodySize),
                ),
                topLeft = Offset(pad, pad),
                size = Size(bodySize, bodySize),
                cornerRadius = corner,
            )

            // Subtle glossy specular rim
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.85f), Color.Transparent),
                ),
                topLeft = Offset(pad + 1.5f, pad + 1.5f),
                size = Size(bodySize - 3f, bodySize - 3f),
                cornerRadius = corner,
                style = Stroke(width = w * 0.028f),
            )

            // Subtle accent trim when active
            if (isInteractive || isRolling) {
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.55f),
                    topLeft = Offset(pad, pad),
                    size = Size(bodySize, bodySize),
                    cornerRadius = corner,
                    style = Stroke(width = w * 0.025f),
                )
            }

            // Pips
            val cx = pad + bodySize * 0.5f
            val cy = pad + bodySize * 0.5f
            val dx = bodySize * 0.25f
            val dy = bodySize * 0.25f
            val pipRadius = if (safeFace == 1) bodySize * 0.125f else bodySize * 0.095f
            val pipColor = if (safeFace == 1) LudoRedBase else Color(0xFF1F2730)

            val pipCoords = when (safeFace) {
                1 -> listOf(Offset(cx, cy))
                2 -> listOf(Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy))
                3 -> listOf(Offset(cx - dx, cy - dy), Offset(cx, cy), Offset(cx + dx, cy + dy))
                4 -> listOf(
                    Offset(cx - dx, cy - dy), Offset(cx + dx, cy - dy),
                    Offset(cx - dx, cy + dy), Offset(cx + dx, cy + dy),
                )
                5 -> listOf(
                    Offset(cx - dx, cy - dy), Offset(cx + dx, cy - dy),
                    Offset(cx, cy),
                    Offset(cx - dx, cy + dy), Offset(cx + dx, cy + dy),
                )
                else -> listOf(
                    Offset(cx - dx, cy - dy), Offset(cx + dx, cy - dy),
                    Offset(cx - dx, cy), Offset(cx + dx, cy),
                    Offset(cx - dx, cy + dy), Offset(cx + dx, cy + dy),
                )
            }

            for (p in pipCoords) {
                // Recessed rim
                drawCircle(
                    color = Color.White.copy(alpha = 0.7f),
                    radius = pipRadius * 1.15f,
                    center = Offset(p.x, p.y + 1.2f),
                )
                // Main pip sphere
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = if (safeFace == 1) {
                            listOf(Color(0xFFFF6B6B), pipColor, Color(0xFF6B0A0A))
                        } else {
                            listOf(Color(0xFF475461), pipColor, Color(0xFF0A0D11))
                        },
                        center = Offset(p.x - pipRadius * 0.25f, p.y - pipRadius * 0.25f),
                        radius = pipRadius * 1.35f,
                    ),
                    radius = pipRadius,
                    center = p,
                )
                // Tiny specular glint
                drawCircle(
                    color = if (safeFace == 1) BrassDeep.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.28f),
                    radius = pipRadius * 0.28f,
                    center = Offset(p.x - pipRadius * 0.28f, p.y - pipRadius * 0.28f),
                )
            }
        }
    }
}
