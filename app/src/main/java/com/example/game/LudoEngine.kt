package com.example.game

import kotlin.random.Random

/**
 * Pure, deterministic classic Ludo rules engine.
 * Safe for JVM unit testing and UI state management.
 */
object LudoEngine {

    fun createGame(config: MatchConfig): GameState {
        val players = config.players.map { p ->
            PlayerState(
                color = p.color,
                name = p.name,
                isAi = p.isAi,
                aiDifficulty = p.aiDifficulty,
            )
        }
        val first = players.first()
        return GameState(
            config = config,
            players = players,
            activePlayerIndex = 0,
            turnPhase = TurnPhase.AWAITING_ROLL,
            statusBanner = "${first.name}'s turn — tap die to roll",
        )
    }

    fun rollDice(random: Random = Random.Default): Int = random.nextInt(1, 7)

    /** Returns token IDs (0..3) that the active player can legally move with [diceValue]. */
    fun getValidTokenIds(player: PlayerState, diceValue: Int): List<Int> {
        if (diceValue !in 1..6) return emptyList()
        return player.tokens.filter { token ->
            when {
                token.isFinished -> false
                token.isInYard -> diceValue == 6
                else -> token.step + diceValue <= Token.FINISHED_STEP
            }
        }.map { it.id }
    }

    /** Returns destination step if [token] moves by [diceValue], or null if invalid. */
    fun destinationStep(token: Token, diceValue: Int): Int? = when {
        token.isFinished -> null
        token.isInYard -> if (diceValue == 6) 0 else null
        else -> (token.step + diceValue).takeIf { it <= Token.FINISHED_STEP }
    }

    /**
     * Applies a dice roll to [state]. Handles:
     * - Triple-six forfeit (if enabled)
     * - Computing legal token moves
     * - Auto-skipping turn when no legal moves exist
     */
    fun applyRoll(state: GameState, diceValue: Int): GameState {
        if (state.isGameOver) return state
        val player = state.activePlayer
        val newConsecutiveSixes = if (diceValue == 6) state.consecutiveSixes + 1 else 0
        val updatedPlayers = state.players.toMutableList()
        if (diceValue == 6) {
            updatedPlayers[state.activePlayerIndex] = player.copy(sixesRolled = player.sixesRolled + 1)
        }

        // Classic Triple-6 forfeit rule
        if (state.config.rules.forfeitOnTripleSix && newConsecutiveSixes >= 3) {
            val event = MoveEvent(
                moveNumber = state.history.size + 1,
                playerColor = player.color,
                playerName = player.name,
                isAi = player.isAi,
                aiDifficulty = if (player.isAi) player.aiDifficulty else null,
                diceValue = diceValue,
                tokenId = null,
                summary = "Three 6s — Turn Forfeited",
                detail = "${player.name} rolled a third consecutive 6 and passed the die.",
                isForfeit = true,
            )
            val nextIdx = findNextActivePlayerIndex(updatedPlayers, state.activePlayerIndex)
            val nextPlayer = updatedPlayers[nextIdx]
            return state.copy(
                players = updatedPlayers,
                diceValue = diceValue,
                consecutiveSixes = 0,
                validTokenIds = emptyList(),
                activePlayerIndex = nextIdx,
                turnPhase = TurnPhase.AWAITING_ROLL,
                turnCount = state.turnCount + 1,
                history = listOf(event) + state.history,
                statusBanner = "${player.name} rolled 3 sixes! ${nextPlayer.name}'s turn",
                lastAiInsight = null,
                lastRollTokenId = state.lastRollTokenId + 1,
            )
        }

        val currentPlayer = updatedPlayers[state.activePlayerIndex]
        val validIds = getValidTokenIds(currentPlayer, diceValue)
        if (validIds.isEmpty()) {
            val event = MoveEvent(
                moveNumber = state.history.size + 1,
                playerColor = currentPlayer.color,
                playerName = currentPlayer.name,
                isAi = currentPlayer.isAi,
                aiDifficulty = if (currentPlayer.isAi) currentPlayer.aiDifficulty else null,
                diceValue = diceValue,
                tokenId = null,
                summary = "Rolled $diceValue — No valid move",
                detail = "${currentPlayer.name} had no movable tokens.",
            )
            // If rolled 6 with no valid move (rare: all non-yard tokens near end), keep turn? No, pass or keep:
            // Classic rule: with zero legal moves, turn passes unless still allowed; passing prevents infinite loops.
            val nextIdx = findNextActivePlayerIndex(updatedPlayers, state.activePlayerIndex)
            val nextPlayer = updatedPlayers[nextIdx]
            return state.copy(
                players = updatedPlayers,
                diceValue = diceValue,
                consecutiveSixes = 0,
                validTokenIds = emptyList(),
                activePlayerIndex = nextIdx,
                turnPhase = TurnPhase.AWAITING_ROLL,
                turnCount = state.turnCount + 1,
                history = listOf(event) + state.history,
                statusBanner = "${currentPlayer.name} rolled $diceValue (no moves) • ${nextPlayer.name}'s turn",
                lastAiInsight = null,
                lastRollTokenId = state.lastRollTokenId + 1,
            )
        }

        return state.copy(
            players = updatedPlayers,
            diceValue = diceValue,
            consecutiveSixes = newConsecutiveSixes,
            validTokenIds = validIds,
            turnPhase = TurnPhase.AWAITING_MOVE,
            statusBanner = if (currentPlayer.isAi) {
                "${currentPlayer.name} (${currentPlayer.aiDifficulty.displayName}) rolled $diceValue — thinking…"
            } else {
                "${currentPlayer.name} rolled $diceValue — choose a highlighted token"
            },
            lastRollTokenId = state.lastRollTokenId + 1,
        )
    }

    /**
     * Executes moving [tokenId] for the active player using [state.diceValue].
     * Returns null if move is illegal.
     */
    fun applyMove(
        state: GameState,
        tokenId: Int,
        aiReason: String? = null,
    ): MoveResolution? {
        val dice = state.diceValue ?: return null
        if (state.isGameOver) return null
        val player = state.activePlayer
        val token = player.tokens.firstOrNull { it.id == tokenId } ?: return null
        val destStep = destinationStep(token, dice) ?: return null

        val updatedPlayers = state.players.toMutableList()
        val movedToken = token.copy(step = destStep)
        val deltaSteps = if (token.isInYard) 1 else (destStep - token.step)
        val newTokens = player.tokens.map { if (it.id == tokenId) movedToken else it }

        val destTrackIdx = movedToken.trackIndex
        val landedSafe = destTrackIdx != null && LudoBoardGeometry.isSafeTrackIndex(destTrackIdx)
        val reachedHome = movedToken.isFinished

        // Check captures (only on non-safe shared track squares)
        val capturedList = mutableListOf<Pair<PlayerColor, Int>>()
        if (destTrackIdx != null && !landedSafe) {
            for (i in updatedPlayers.indices) {
                if (i == state.activePlayerIndex) continue
                val opp = updatedPlayers[i]
                val hitTokens = opp.tokens.filter { it.trackIndex == destTrackIdx }
                if (hitTokens.isNotEmpty()) {
                    hitTokens.forEach { capturedList += opp.color to it.id }
                    updatedPlayers[i] = opp.copy(
                        tokens = opp.tokens.map { t ->
                            if (t.trackIndex == destTrackIdx) t.copy(step = Token.HOME_YARD_STEP) else t
                        },
                        timesCaptured = opp.timesCaptured + hitTokens.size,
                    )
                }
            }
        }

        var updatedFinishOrder = state.finishOrder
        var updatedPlayer = player.copy(
            tokens = newTokens,
            captures = player.captures + capturedList.size,
            totalStepsMoved = player.totalStepsMoved + deltaSteps,
        )
        var assignedRank: Int? = null
        if (updatedPlayer.hasWon && updatedPlayer.rank == null) {
            assignedRank = updatedFinishOrder.size + 1
            updatedPlayer = updatedPlayer.copy(rank = assignedRank)
            updatedFinishOrder = updatedFinishOrder + updatedPlayer.color
        }
        updatedPlayers[state.activePlayerIndex] = updatedPlayer

        // Determine if game ends (all but one player finished, or first winner in 2-player)
        val unfinishedCount = updatedPlayers.count { !it.hasWon }
        val gameOver = unfinishedCount <= 1

        // Bonus turn rules: rolled 6, captured opponent, or entered final Home
        val bonusFromSix = dice == 6
        val bonusFromCapture = state.config.rules.bonusTurnOnCapture && capturedList.isNotEmpty()
        val bonusFromHome = state.config.rules.bonusTurnOnHome && reachedHome
        val grantsBonusTurn = !gameOver && !updatedPlayer.hasWon && (bonusFromSix || bonusFromCapture || bonusFromHome)

        val finalFinishOrder = if (gameOver) {
            val remaining = updatedPlayers.filter { it.rank == null }
                .sortedByDescending { p -> p.tokens.sumOf { it.step.coerceAtLeast(0) } }
            remaining.forEachIndexed { idx, p ->
                val pIdx = updatedPlayers.indexOfFirst { it.color == p.color }
                if (pIdx >= 0) {
                    updatedPlayers[pIdx] = updatedPlayers[pIdx].copy(rank = updatedFinishOrder.size + idx + 1)
                }
            }
            updatedFinishOrder + remaining.map { it.color }
        } else {
            updatedFinishOrder
        }

        val nextIdx = if (gameOver) {
            state.activePlayerIndex
        } else if (grantsBonusTurn) {
            state.activePlayerIndex
        } else {
            findNextActivePlayerIndex(updatedPlayers, state.activePlayerIndex)
        }
        val nextPlayer = updatedPlayers[nextIdx]

        val summary = buildString {
            when {
                token.isInYard -> append("Entered board (Pawn #${tokenId + 1})")
                reachedHome -> append("Pawn #${tokenId + 1} reached Home!")
                capturedList.isNotEmpty() -> {
                    val oppName = capturedList.first().first.displayName
                    append("Captured $oppName Pawn!")
                }
                landedSafe -> append("Pawn #${tokenId + 1} safe on star")
                else -> append("Moved Pawn #${tokenId + 1} (+$dice)")
            }
        }
        val detail = buildString {
            append("${player.name} rolled $dice")
            if (capturedList.isNotEmpty()) append(" • Sent ${capturedList.size} back to yard")
            if (reachedHome) append(" • ${updatedPlayer.finishedCount}/4 home")
            if (assignedRank == 1) append(" • Crowned Champion!")
            else if (grantsBonusTurn) append(" • Bonus turn!")
        }

        val event = MoveEvent(
            moveNumber = state.history.size + 1,
            playerColor = player.color,
            playerName = player.name,
            isAi = player.isAi,
            aiDifficulty = if (player.isAi) player.aiDifficulty else null,
            diceValue = dice,
            tokenId = tokenId,
            summary = summary,
            detail = detail,
            isCapture = capturedList.isNotEmpty(),
            isHomeEntry = reachedHome,
            isSixBonus = bonusFromSix && grantsBonusTurn,
            isSafeZone = landedSafe,
            aiReason = aiReason,
        )

        val banner = when {
            gameOver -> "${finalFinishOrder.first().displayName} wins the Royal Crown!"
            assignedRank == 1 -> "${player.name} finishes 1st! ${nextPlayer.name}'s turn"
            capturedList.isNotEmpty() && grantsBonusTurn -> "CAPTURE! ${player.name} gets a bonus roll!"
            reachedHome && grantsBonusTurn -> "HOME! ${player.name} gets a bonus roll!"
            bonusFromSix && grantsBonusTurn -> "${player.name} rolled a 6 — roll again!"
            else -> "${nextPlayer.name}'s turn"
        }

        val newState = state.copy(
            players = updatedPlayers,
            activePlayerIndex = nextIdx,
            turnPhase = if (gameOver) TurnPhase.GAME_OVER else TurnPhase.AWAITING_ROLL,
            diceValue = if (gameOver) dice else null,
            consecutiveSixes = if (grantsBonusTurn && bonusFromSix) state.consecutiveSixes else 0,
            validTokenIds = emptyList(),
            history = listOf(event) + state.history,
            turnCount = if (grantsBonusTurn) state.turnCount else state.turnCount + 1,
            finishOrder = finalFinishOrder,
            statusBanner = banner,
            lastAiInsight = if (player.isAi) aiReason else null,
        )

        return MoveResolution(
            newState = newState,
            movedColor = player.color,
            tokenId = tokenId,
            fromStep = token.step,
            toStep = destStep,
            capturedTokens = capturedList,
            reachedHome = reachedHome,
            landedSafe = landedSafe,
            grantsBonusTurn = grantsBonusTurn,
            winnerRankAssigned = assignedRank,
            event = event,
        )
    }

    /** Returns circular forward distance from [fromTrack] to [toTrack] along the 52-square track. */
    fun forwardTrackDistance(fromTrack: Int, toTrack: Int): Int =
        (toTrack - fromTrack + Token.BOARD_TRACK_SIZE) % Token.BOARD_TRACK_SIZE

    fun findNextActivePlayerIndex(players: List<PlayerState>, currentIndex: Int): Int {
        for (offset in 1..players.size) {
            val idx = (currentIndex + offset) % players.size
            if (!players[idx].hasWon) return idx
        }
        return currentIndex
    }
}
