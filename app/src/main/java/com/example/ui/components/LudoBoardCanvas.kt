package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.game.BoardPoint
import com.example.game.GameState
import com.example.game.LudoBoardGeometry
import com.example.game.PlayerColor
import com.example.game.Token
import com.example.game.TurnPhase
import com.example.ui.theme.BoardWoodDark
import com.example.ui.theme.BoardWoodLight
import com.example.ui.theme.BoardWoodMid
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassDeep
import com.example.ui.theme.BrassPrimary
import com.example.ui.theme.IvoryTile
import com.example.ui.theme.IvoryTileEdge
import com.example.viewmodel.CaptureBurst
import com.example.viewmodel.TokenVisualAnim
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Full 3D-style Royal Ludo board rendered on a crisp high-FPS Compose Canvas.
 * Features walnut & brass beveled frame, recessed home yards, gleaming safe stars,
 * center crown triangles, 3D glass pawns with hop elevation, stack fanning, valid-move halos,
 * and capture shockwave bursts.
 */
@Composable
fun LudoBoardCanvas(
    gameState: GameState,
    tokenAnims: Map<Pair<PlayerColor, Int>, TokenVisualAnim>,
    captureBurst: CaptureBurst?,
    modifier: Modifier = Modifier,
    onTokenTapped: (PlayerColor, Int) -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "board_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "token_pulse",
    )

    val validSet = if (
        gameState.turnPhase == TurnPhase.AWAITING_MOVE && !gameState.activePlayer.isAi
    ) {
        gameState.validTokenIds.map { gameState.activePlayer.color to it }.toSet()
    } else {
        emptySet()
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics {
                contentDescription = "Ludo game board. Active player: ${gameState.activePlayer.name}."
            }
            .testTag("ludo_board_canvas")
            .pointerInput(gameState.activePlayer.color, validSet, gameState.turnPhase) {
                detectTapGestures { tapOffset ->
                    if (validSet.isEmpty()) return@detectTapGestures
                    val framePad = size.width * 0.036f
                    val boardPx = size.width - framePad * 2f
                    val cellPx = boardPx / LudoBoardGeometry.GRID_SIZE
                    val activePlayer = gameState.activePlayer

                    val visualPositions = computeStackedPositions(gameState, tokenAnims)
                    var bestHit: Pair<PlayerColor, Int>? = null
                    var bestDist = cellPx * 1.15f // generous mobile touch hit radius

                    for (tokenId in gameState.validTokenIds) {
                        val key = activePlayer.color to tokenId
                        val pos = visualPositions[key]?.first ?: continue
                        val px = framePad + pos.col * cellPx
                        val py = framePad + pos.row * cellPx
                        val dist = hypot(tapOffset.x - px, tapOffset.y - py)
                        if (dist < bestDist) {
                            bestDist = dist
                            bestHit = key
                        }
                    }

                    if (bestHit != null) {
                        onTokenTapped(bestHit.first, bestHit.second)
                    }
                }
            }
    ) {
        val total = size.width
        val framePad = total * 0.036f
        val boardPx = total - framePad * 2f
        val cell = boardPx / LudoBoardGeometry.GRID_SIZE

        // 1. Deep outer shadow & carved walnut-brass board frame
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.52f),
            topLeft = Offset(total * 0.008f, total * 0.018f),
            size = Size(total - total * 0.016f, total - total * 0.008f),
            cornerRadius = CornerRadius(total * 0.055f),
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(BoardWoodLight, BoardWoodMid, BoardWoodDark),
                start = Offset.Zero,
                end = Offset(total, total),
            ),
            topLeft = Offset.Zero,
            size = Size(total, total),
            cornerRadius = CornerRadius(total * 0.052f),
        )
        // Outer brass inlay trim
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(BrassBright, BrassPrimary, BrassDeep, BrassBright),
                start = Offset.Zero,
                end = Offset(total, total),
            ),
            topLeft = Offset(framePad * 0.25f, framePad * 0.25f),
            size = Size(total - framePad * 0.5f, total - framePad * 0.5f),
            cornerRadius = CornerRadius(total * 0.044f),
            style = Stroke(width = framePad * 0.16f),
        )
        // Corner brass studs
        val studInset = framePad * 0.52f
        for (sx in listOf(studInset, total - studInset)) {
            for (sy in listOf(studInset, total - studInset)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(BrassBright, BrassDeep),
                        center = Offset(sx - 1.5f, sy - 1.5f),
                    ),
                    radius = framePad * 0.14f,
                    center = Offset(sx, sy),
                )
            }
        }

        // Inner board plate background
        drawRoundRect(
            color = IvoryTileEdge,
            topLeft = Offset(framePad, framePad),
            size = Size(boardPx, boardPx),
            cornerRadius = CornerRadius(total * 0.022f),
        )

        // 2. Shared 52-square track tiles with subtle bevel
        for ((trackIdx, coords) in LudoBoardGeometry.sharedTrackCells.withIndex()) {
            val (c, r) = coords
            val left = framePad + c * cell
            val top = framePad + r * cell
            val owner = LudoBoardGeometry.startSquareOwner[trackIdx]
            val isStar = trackIdx in LudoBoardGeometry.starOnlyIndices

            val fill = when {
                owner != null -> owner.baseColor
                isStar -> Color(0xFFF6EFDC)
                else -> IvoryTile
            }
            drawBoardTile(left, top, cell, fill, owner?.darkColor ?: IvoryTileEdge)

            if (owner != null) {
                // Start square shield star
                drawSafeStar(
                    center = Offset(left + cell * 0.5f, top + cell * 0.5f),
                    outerRadius = cell * 0.28f,
                    color = Color.White.copy(alpha = 0.85f),
                    outlineColor = owner.darkColor.copy(alpha = 0.5f),
                )
            } else if (isStar) {
                // Starred safe square
                drawCircle(
                    color = BrassPrimary.copy(alpha = 0.16f),
                    radius = cell * 0.38f,
                    center = Offset(left + cell * 0.5f, top + cell * 0.5f),
                )
                drawSafeStar(
                    center = Offset(left + cell * 0.5f, top + cell * 0.5f),
                    outerRadius = cell * 0.29f,
                    color = BrassPrimary,
                    outlineColor = BrassDeep,
                )
            }
        }

        // 3. Colored Home Columns & entry arrows
        for (color in PlayerColor.entries) {
            val colCells = LudoBoardGeometry.homeColumnCells(color)
            for ((idx, coords) in colCells.withIndex()) {
                val (c, r) = coords
                val left = framePad + c * cell
                val top = framePad + r * cell
                drawBoardTile(left, top, cell, color.baseColor, color.darkColor)
                // Glossy inner highlight strip
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.14f),
                    topLeft = Offset(left + cell * 0.12f, top + cell * 0.12f),
                    size = Size(cell * 0.76f, cell * 0.34f),
                    cornerRadius = CornerRadius(cell * 0.08f),
                )
                if (idx == 4) {
                    drawHomeArrow(color, Offset(left + cell * 0.5f, top + cell * 0.5f), cell * 0.22f)
                }
            }
        }

        // Entry arrow chevrons on outer turn squares (50, 11, 24, 37)
        drawEntryArrow(PlayerColor.RED, framePad, cell, 7, 14)
        drawEntryArrow(PlayerColor.GREEN, framePad, cell, 0, 7)
        drawEntryArrow(PlayerColor.YELLOW, framePad, cell, 7, 0)
        drawEntryArrow(PlayerColor.BLUE, framePad, cell, 14, 7)

        // 4. Four Home Yards (6x6 each)
        val activeColor = gameState.activePlayer.color
        for (color in PlayerColor.entries) {
            val isParticipating = gameState.players.any { it.color == color }
            val isActiveYard = isParticipating && color == activeColor && !gameState.isGameOver
            drawHomeYard(
                color = color,
                framePad = framePad,
                cell = cell,
                isParticipating = isParticipating,
                isActive = isActiveYard,
                pulse = pulse,
            )
        }

        // 5. Center 3x3 Home Crown Triangle
        drawCenterHome(framePad, cell, pulse)

        // 6. Capture shockwave burst behind flying tokens
        if (captureBurst != null) {
            val bx = framePad + captureBurst.position.col * cell
            val by = framePad + captureBurst.position.row * cell
            val p = captureBurst.progress
            val radius = cell * (0.35f + p * 1.45f)
            drawCircle(
                color = BrassBright.copy(alpha = (1f - p) * 0.9f),
                radius = radius,
                center = Offset(bx, by),
                style = Stroke(width = cell * (0.14f * (1f - p) + 0.02f)),
            )
            // Spark particles radiating outward
            for (i in 0 until 10) {
                val angle = (i * 36.0) * PI / 180.0
                val dist = cell * (0.2f + p * 1.35f)
                val sx = bx + cos(angle).toFloat() * dist
                val sy = by + sin(angle).toFloat() * dist
                drawCircle(
                    color = if (i % 2 == 0) BrassBright.copy(alpha = 1f - p) else captureBurst.color.lightColor.copy(alpha = 1f - p),
                    radius = cell * 0.09f * (1f - p * 0.6f),
                    center = Offset(sx, sy),
                )
            }
        }

        // 7. Render all 3D Pawns sorted by row (painter's depth order), animating pawns on top!
        val stacked = computeStackedPositions(gameState, tokenAnims)
        val drawList = buildList {
            for (player in gameState.players) {
                for (token in player.tokens) {
                    val key = player.color to token.id
                    val entry = stacked[key] ?: continue
                    val anim = tokenAnims[key]
                    add(
                        Triple(
                            token,
                            entry,
                            anim,
                        )
                    )
                }
            }
        }.sortedWith(
            compareBy<Triple<Token, Pair<BoardPoint, Float>, TokenVisualAnim?>>(
                { if (it.third != null) 2 else if ((it.first.color to it.first.id) in validSet) 1 else 0 },
                { it.second.first.row },
            )
        )

        for ((token, posScale, anim) in drawList) {
            val (pt, scaleFactor) = posScale
            val isValid = (token.color to token.id) in validSet
            val hopLift = anim?.hopElevation ?: 0f
            val baseX = framePad + pt.col * cell
            val baseY = framePad + pt.row * cell
            draw3DPawn(
                center = Offset(baseX, baseY),
                cellSize = cell,
                scale = scaleFactor,
                color = token.color,
                isValidMove = isValid,
                hopLift = hopLift,
                pulse = pulse,
                isFinished = token.isFinished,
            )
        }
    }
}

/** Groups tokens occupying the same board point and fans them neatly so every token stays clearly visible. */
private fun computeStackedPositions(
    gameState: GameState,
    tokenAnims: Map<Pair<PlayerColor, Int>, TokenVisualAnim>,
): Map<Pair<PlayerColor, Int>, Pair<BoardPoint, Float>> {
    val result = mutableMapOf<Pair<PlayerColor, Int>, Pair<BoardPoint, Float>>()
    val grouped = mutableMapOf<Pair<Int, Int>, MutableList<Pair<PlayerColor, Int>>>()

    for (player in gameState.players) {
        for (token in player.tokens) {
            val key = player.color to token.id
            val anim = tokenAnims[key]
            if (anim != null) {
                result[key] = anim.position to 1.0f
            } else {
                val pt = LudoBoardGeometry.tokenBoardPoint(player.color, token.id, token.step)
                if (token.isInYard || token.isFinished) {
                    result[key] = pt to if (token.isFinished) 0.72f else 1.02f
                } else {
                    val bucket = (pt.col * 10).toInt() to (pt.row * 10).toInt()
                    grouped.getOrPut(bucket) { mutableListOf() }.add(key)
                }
            }
        }
    }

    for ((bucket, keys) in grouped) {
        val centerCol = bucket.first / 10f
        val centerRow = bucket.second / 10f
        if (keys.size == 1) {
            result[keys.first()] = BoardPoint(centerCol, centerRow) to 1.0f
        } else {
            val scale = when (keys.size) {
                2 -> 0.80f
                3 -> 0.72f
                else -> 0.65f
            }
            val spread = 0.22f
            keys.forEachIndexed { idx, key ->
                val offset = when (keys.size) {
                    2 -> if (idx == 0) Offset(-spread * 0.85f, -spread * 0.2f) else Offset(spread * 0.85f, spread * 0.2f)
                    3 -> when (idx) {
                        0 -> Offset(-spread * 0.85f, spread * 0.55f)
                        1 -> Offset(spread * 0.85f, spread * 0.55f)
                        else -> Offset(0f, -spread * 0.75f)
                    }
                    else -> {
                        val angle = (idx * 360f / keys.size + 45f) * PI / 180.0
                        Offset(cos(angle).toFloat() * spread, sin(angle).toFloat() * spread)
                    }
                }
                result[key] = BoardPoint(centerCol + offset.x, centerRow + offset.y) to scale
            }
        }
    }
    return result
}

private fun DrawScope.drawBoardTile(
    left: Float,
    top: Float,
    cell: Float,
    fill: Color,
    edgeColor: Color,
) {
    val gap = cell * 0.035f
    drawRoundRect(
        color = edgeColor,
        topLeft = Offset(left + gap, top + gap),
        size = Size(cell - gap * 2f, cell - gap * 2f),
        cornerRadius = CornerRadius(cell * 0.12f),
    )
    drawRoundRect(
        color = fill,
        topLeft = Offset(left + gap + 0.8f, top + gap + 0.8f),
        size = Size(cell - gap * 2f - 1.6f, cell - gap * 2f - 2.4f),
        cornerRadius = CornerRadius(cell * 0.10f),
    )
}

private fun DrawScope.drawHomeYard(
    color: PlayerColor,
    framePad: Float,
    cell: Float,
    isParticipating: Boolean,
    isActive: Boolean,
    pulse: Float,
) {
    val left = framePad + color.baseCol * cell
    val top = framePad + color.baseRow * cell
    val yardSize = cell * 6f
    val dimAlpha = if (isParticipating) 1f else 0.48f

    // Outer recessed colored yard frame
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(color.baseColor.copy(alpha = dimAlpha), color.darkColor.copy(alpha = dimAlpha)),
            start = Offset(left, top),
            end = Offset(left + yardSize, top + yardSize),
        ),
        topLeft = Offset(left + 1.5f, top + 1.5f),
        size = Size(yardSize - 3f, yardSize - 3f),
        cornerRadius = CornerRadius(cell * 0.35f),
    )

    // Active turn glowing brass border around the active player's yard
    if (isActive) {
        drawRoundRect(
            color = BrassBright.copy(alpha = 0.55f + pulse * 0.45f),
            topLeft = Offset(left + 2.5f, top + 2.5f),
            size = Size(yardSize - 5f, yardSize - 5f),
            cornerRadius = CornerRadius(cell * 0.34f),
            style = Stroke(width = cell * 0.13f),
        )
    }

    // Inner cream ivory square plate
    val inset = cell * 0.88f
    val innerSize = yardSize - inset * 2f
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.16f),
        topLeft = Offset(left + inset, top + inset + cell * 0.06f),
        size = Size(innerSize, innerSize),
        cornerRadius = CornerRadius(cell * 0.38f),
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(IvoryTile, Color(0xFFF0E8D4)),
        ),
        topLeft = Offset(left + inset, top + inset),
        size = Size(innerSize, innerSize),
        cornerRadius = CornerRadius(cell * 0.38f),
    )

    // 4 circular recessed token pedestals
    for (id in 0 until 4) {
        val pt = LudoBoardGeometry.tokenBoardPoint(color, id, Token.HOME_YARD_STEP)
        val cx = framePad + pt.col * cell
        val cy = framePad + pt.row * cell
        drawCircle(
            color = color.darkColor.copy(alpha = 0.25f * dimAlpha),
            radius = cell * 0.62f,
            center = Offset(cx, cy + cell * 0.04f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.tintColor, color.baseColor.copy(alpha = 0.35f * dimAlpha)),
                center = Offset(cx - cell * 0.1f, cy - cell * 0.1f),
            ),
            radius = cell * 0.56f,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = color.baseColor.copy(alpha = 0.72f * dimAlpha),
            radius = cell * 0.56f,
            center = Offset(cx, cy),
            style = Stroke(width = cell * 0.08f),
        )
    }
}

private fun DrawScope.drawCenterHome(framePad: Float, cell: Float, pulse: Float) {
    val left = framePad + 6f * cell
    val top = framePad + 6f * cell
    val sizePx = cell * 3f
    val right = left + sizePx
    val bottom = top + sizePx
    val cx = left + sizePx * 0.5f
    val cy = top + sizePx * 0.5f

    // Green (left)
    drawPath(
        path = Path().apply { moveTo(left, top); lineTo(left, bottom); lineTo(cx, cy); close() },
        brush = Brush.linearGradient(
            colors = listOf(PlayerColor.GREEN.lightColor, PlayerColor.GREEN.baseColor, PlayerColor.GREEN.darkColor),
            start = Offset(left, cy), end = Offset(cx, cy),
        ),
    )
    // Yellow (top)
    drawPath(
        path = Path().apply { moveTo(left, top); lineTo(right, top); lineTo(cx, cy); close() },
        brush = Brush.linearGradient(
            colors = listOf(PlayerColor.YELLOW.lightColor, PlayerColor.YELLOW.baseColor, PlayerColor.YELLOW.darkColor),
            start = Offset(cx, top), end = Offset(cx, cy),
        ),
    )
    // Blue (right)
    drawPath(
        path = Path().apply { moveTo(right, top); lineTo(right, bottom); lineTo(cx, cy); close() },
        brush = Brush.linearGradient(
            colors = listOf(PlayerColor.BLUE.lightColor, PlayerColor.BLUE.baseColor, PlayerColor.BLUE.darkColor),
            start = Offset(right, cy), end = Offset(cx, cy),
        ),
    )
    // Red (bottom)
    drawPath(
        path = Path().apply { moveTo(left, bottom); lineTo(right, bottom); lineTo(cx, cy); close() },
        brush = Brush.linearGradient(
            colors = listOf(PlayerColor.RED.lightColor, PlayerColor.RED.baseColor, PlayerColor.RED.darkColor),
            start = Offset(cx, bottom), end = Offset(cx, cy),
        ),
    )

    // Crisp brass divider diagonals
    val lineColor = IvoryTile.copy(alpha = 0.8f)
    drawLine(lineColor, Offset(left, top), Offset(right, bottom), strokeWidth = cell * 0.055f)
    drawLine(lineColor, Offset(right, top), Offset(left, bottom), strokeWidth = cell * 0.055f)

    // Royal central gold medallion
    drawCircle(
        color = BrassBright.copy(alpha = 0.25f + pulse * 0.2f),
        radius = cell * 0.62f,
        center = Offset(cx, cy),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(BrassBright, BrassPrimary, BrassDeep),
            center = Offset(cx - cell * 0.1f, cy - cell * 0.1f),
        ),
        radius = cell * 0.44f,
        center = Offset(cx, cy),
    )
    drawSafeStar(
        center = Offset(cx, cy),
        outerRadius = cell * 0.24f,
        color = Color(0xFF3E2908),
        outlineColor = BrassBright,
    )
}

private fun DrawScope.drawEntryArrow(color: PlayerColor, framePad: Float, cell: Float, col: Int, row: Int) {
    val cx = framePad + (col + 0.5f) * cell
    val cy = framePad + (row + 0.5f) * cell
    drawHomeArrow(color, Offset(cx, cy), cell * 0.23f, tint = color.baseColor)
}

private fun DrawScope.drawHomeArrow(
    color: PlayerColor,
    center: Offset,
    radius: Float,
    tint: Color = Color.White.copy(alpha = 0.85f),
) {
    val angle = when (color) {
        PlayerColor.RED -> -90.0
        PlayerColor.GREEN -> 0.0
        PlayerColor.YELLOW -> 90.0
        PlayerColor.BLUE -> 180.0
    }
    val rad = angle * PI / 180.0
    val tip = Offset(
        center.x + cos(rad).toFloat() * radius,
        center.y + sin(rad).toFloat() * radius,
    )
    val leftWing = Offset(
        center.x + cos(rad + 2.35).toFloat() * radius * 0.9f,
        center.y + sin(rad + 2.35).toFloat() * radius * 0.9f,
    )
    val rightWing = Offset(
        center.x + cos(rad - 2.35).toFloat() * radius * 0.9f,
        center.y + sin(rad - 2.35).toFloat() * radius * 0.9f,
    )
    val path = Path().apply {
        moveTo(leftWing.x, leftWing.y)
        lineTo(tip.x, tip.y)
        lineTo(rightWing.x, rightWing.y)
    }
    drawPath(path, color = tint, style = Stroke(width = radius * 0.34f, cap = StrokeCap.Round))
}

private fun DrawScope.drawSafeStar(
    center: Offset,
    outerRadius: Float,
    color: Color,
    outlineColor: Color,
) {
    val innerRadius = outerRadius * 0.44f
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = (-90.0 + i * 36.0) * PI / 180.0
        val x = center.x + cos(angle).toFloat() * r
        val y = center.y + sin(angle).toFloat() * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
    drawPath(path, color = outlineColor, style = Stroke(width = outerRadius * 0.12f))
}

/**
 * Renders a glossy 3D beveled pawn token with tapered drop shadow, glass dome specular gleam,
 * pulsing golden valid-move halo, and parabolic hop elevation.
 */
private fun DrawScope.draw3DPawn(
    center: Offset,
    cellSize: Float,
    scale: Float,
    color: PlayerColor,
    isValidMove: Boolean,
    hopLift: Float,
    pulse: Float,
    isFinished: Boolean,
) {
    val r = cellSize * 0.36f * scale
    val liftPx = hopLift * cellSize * 0.58f
    val bouncePx = if (isValidMove && hopLift == 0f) pulse * cellSize * 0.09f else 0f
    val pawnCenter = Offset(center.x, center.y - liftPx - bouncePx - r * 0.16f)

    // Pulsing valid move halo on the tile surface
    if (isValidMove) {
        val haloRadius = r * (1.25f + pulse * 0.36f)
        drawCircle(
            color = BrassBright.copy(alpha = 0.28f + (1f - pulse) * 0.38f),
            radius = haloRadius,
            center = center,
        )
        drawCircle(
            color = BrassBright,
            radius = r * (1.18f + pulse * 0.14f),
            center = center,
            style = Stroke(width = cellSize * 0.075f),
        )
    }

    // Elliptical contact shadow on the board
    val shadowScale = (1f - hopLift * 0.35f).coerceAtLeast(0.55f)
    drawOval(
        color = Color.Black.copy(alpha = (0.36f - hopLift * 0.16f).coerceAtLeast(0.14f)),
        topLeft = Offset(center.x - r * 0.92f * shadowScale, center.y - r * 0.12f * shadowScale),
        size = Size(r * 1.84f * shadowScale, r * 0.72f * shadowScale),
    )

    // Tapered metallic/ivory base rim
    val baseY = pawnCenter.y + r * 0.28f
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(color.darkColor, Color(0xFF1A1A1A).copy(alpha = 0.85f)),
            startY = baseY - r * 0.4f,
            endY = baseY + r * 0.5f,
        ),
        topLeft = Offset(pawnCenter.x - r * 0.96f, baseY - r * 0.36f),
        size = Size(r * 1.92f, r * 0.78f),
    )
    // Ivory ring collar
    drawOval(
        color = Color.White.copy(alpha = 0.92f),
        topLeft = Offset(pawnCenter.x - r * 0.92f, baseY - r * 0.44f),
        size = Size(r * 1.84f, r * 0.72f),
        style = Stroke(width = r * 0.16f),
    )

    // Pawn dome body with 3D radial lighting
    val domeCenter = Offset(pawnCenter.x, pawnCenter.y - r * 0.08f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White,
                color.lightColor,
                color.baseColor,
                color.darkColor,
            ),
            center = Offset(domeCenter.x - r * 0.28f, domeCenter.y - r * 0.32f),
            radius = r * 1.25f,
        ),
        radius = r * 0.82f,
        center = domeCenter,
    )

    // Fine gold ring if finished inside Home triangle
    drawCircle(
        color = if (isFinished) BrassBright else color.darkColor.copy(alpha = 0.55f),
        radius = r * 0.82f,
        center = domeCenter,
        style = Stroke(width = r * if (isFinished) 0.16f else 0.09f),
    )

    // Crisp glass dome specular glint
    drawOval(
        color = Color.White.copy(alpha = 0.78f),
        topLeft = Offset(domeCenter.x - r * 0.44f, domeCenter.y - r * 0.58f),
        size = Size(r * 0.46f, r * 0.28f),
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = r * 0.12f,
        center = Offset(domeCenter.x + r * 0.22f, domeCenter.y + r * 0.28f),
    )

    // Tiny crown dot inside finished pawns
    if (isFinished) {
        drawCircle(
            color = BrassBright,
            radius = r * 0.24f,
            center = domeCenter,
        )
    }
}
