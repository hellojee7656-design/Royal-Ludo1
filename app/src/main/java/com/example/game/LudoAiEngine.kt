package com.example.game

import kotlin.random.Random

data class AiMoveDecision(
    val tokenId: Int,
    val score: Double,
    val reason: String,
    val difficulty: AiDifficulty,
)

data class ScoredCandidate(
    val tokenId: Int,
    val score: Double,
    val reason: String,
    val isCapture: Boolean,
    val reachesHome: Boolean,
    val entersBoard: Boolean,
    val entersHomeColumn: Boolean,
    val landsSafe: Boolean,
)

/**
 * Intelligent multi-tier AI opponent engine for Royal Ludo.
 *
 * - EASY: Friendly casual play with mild preference for legal progress and random variety.
 * - MEDIUM: Tactical heuristic evaluator prioritizing captures, finishes, exiting yard, and safe zones.
 * - HARD: Full board-state evaluator analyzing threat probabilities, high-value captures,
 *         hunting positioning, home-column immunity, enemy start-square avoidance, and tempo.
 */
object LudoAiEngine {

    fun chooseMove(
        state: GameState,
        difficulty: AiDifficulty,
        random: Random = Random.Default,
    ): AiMoveDecision {
        val dice = state.diceValue ?: error("Cannot choose AI move without a dice value")
        val player = state.activePlayer
        val validIds = state.validTokenIds.ifEmpty { LudoEngine.getValidTokenIds(player, dice) }
        require(validIds.isNotEmpty()) { "No valid moves available for AI" }

        val candidates = evaluateAllMoves(state, player, dice, validIds, difficulty)
        if (candidates.size == 1) {
            val only = candidates.first()
            return AiMoveDecision(
                tokenId = only.tokenId,
                score = only.score,
                reason = only.reason,
                difficulty = difficulty,
            )
        }

        val chosen = when (difficulty) {
            AiDifficulty.EASY -> pickEasyMove(candidates, random)
            AiDifficulty.MEDIUM -> pickMediumMove(candidates, random)
            AiDifficulty.HARD -> candidates.maxBy { it.score }
        }

        return AiMoveDecision(
            tokenId = chosen.tokenId,
            score = chosen.score,
            reason = "${difficulty.displayName}: ${chosen.reason}",
            difficulty = difficulty,
        )
    }

    /** Public evaluator used both by AI decision making and automated tests. */
    fun evaluateAllMoves(
        state: GameState,
        player: PlayerState,
        dice: Int,
        validIds: List<Int>,
        difficulty: AiDifficulty,
    ): List<ScoredCandidate> {
        val opponents = state.players.filter { it.color != player.color && !it.hasWon }
        return validIds.map { tokenId ->
            val token = player.tokens.first { it.id == tokenId }
            val destStep = LudoEngine.destinationStep(token, dice) ?: error("Invalid move $tokenId")
            when (difficulty) {
                AiDifficulty.EASY -> scoreEasy(token, destStep, dice, opponents)
                AiDifficulty.MEDIUM -> scoreMedium(token, destStep, dice, opponents)
                AiDifficulty.HARD -> scoreHard(player, token, destStep, dice, opponents)
            }
        }.sortedByDescending { it.score }
    }

    private fun pickEasyMove(candidates: List<ScoredCandidate>, random: Random): ScoredCandidate {
        // 45% chance to pick a completely random legal move; otherwise pick weighted toward top half.
        if (random.nextDouble() < 0.45) {
            return candidates[random.nextInt(candidates.size)]
        }
        val minScore = candidates.minOf { it.score }
        val weights = candidates.map { (it.score - minScore + 8.0).coerceAtLeast(1.0) }
        val total = weights.sum()
        var roll = random.nextDouble() * total
        for (i in candidates.indices) {
            roll -= weights[i]
            if (roll <= 0.0) return candidates[i]
        }
        return candidates.first()
    }

    private fun pickMediumMove(candidates: List<ScoredCandidate>, random: Random): ScoredCandidate {
        val best = candidates.first()
        // Never miss an obvious capture or home finish on Medium!
        if (best.isCapture || best.reachesHome) return best
        val closeContenders = candidates.filter { best.score - it.score <= 14.0 }
        return if (closeContenders.size > 1 && random.nextDouble() < 0.25) {
            closeContenders[random.nextInt(closeContenders.size)]
        } else {
            best
        }
    }

    private fun scoreEasy(
        token: Token,
        destStep: Int,
        dice: Int,
        opponents: List<PlayerState>,
    ): ScoredCandidate {
        val destTrack = trackIndexForStep(token.color, destStep)
        val isCapture = isCaptureAt(destTrack, opponents)
        val reachesHome = destStep == Token.FINISHED_STEP
        val entersBoard = token.isInYard && destStep == 0
        val entersHomeColumn = token.step <= Token.LAST_SHARED_STEP && destStep >= Token.FIRST_HOME_COL_STEP
        val landsSafe = destTrack != null && LudoBoardGeometry.isSafeTrackIndex(destTrack)

        var score = 10.0 + destStep * 0.15
        val reasons = mutableListOf<String>()
        if (reachesHome) { score += 28.0; reasons += "finish" }
        if (isCapture) { score += 22.0; reasons += "capture" }
        if (entersBoard) { score += 16.0; reasons += "exit yard" }
        if (landsSafe) { score += 8.0; reasons += "safe star" }
        if (reasons.isEmpty()) reasons += "advance +$dice"

        return ScoredCandidate(
            tokenId = token.id,
            score = score,
            reason = reasons.joinToString(", "),
            isCapture = isCapture,
            reachesHome = reachesHome,
            entersBoard = entersBoard,
            entersHomeColumn = entersHomeColumn,
            landsSafe = landsSafe,
        )
    }

    private fun scoreMedium(
        token: Token,
        destStep: Int,
        dice: Int,
        opponents: List<PlayerState>,
    ): ScoredCandidate {
        val srcTrack = token.trackIndex
        val destTrack = trackIndexForStep(token.color, destStep)
        val capturedOpponents = capturedOpponentsAt(destTrack, opponents)
        val isCapture = capturedOpponents.isNotEmpty()
        val reachesHome = destStep == Token.FINISHED_STEP
        val entersBoard = token.isInYard && destStep == 0
        val entersHomeColumn = token.step <= Token.LAST_SHARED_STEP && destStep >= Token.FIRST_HOME_COL_STEP
        val landsSafe = destTrack != null && LudoBoardGeometry.isSafeTrackIndex(destTrack)

        var score = 0.0
        var primaryReason = "Advance +$dice"

        // High-value tactical priorities
        if (isCapture) {
            val victimProgress = capturedOpponents.maxOf { it.step }
            score += 125.0 + victimProgress * 0.9
            primaryReason = "Capture! (sets foe back $victimProgress)"
        }
        if (reachesHome) {
            score += 118.0
            if (!isCapture) primaryReason = "Reach Home (+bonus turn)"
        }
        if (entersBoard) {
            score += 88.0
            if (!isCapture && !reachesHome) primaryReason = "Deploy pawn on 6"
        }
        if (entersHomeColumn && !reachesHome) {
            score += 72.0
            if (!isCapture) primaryReason = "Safe home lane"
        }

        val currentDanger = computeThreatRisk(srcTrack, opponents)
        val destDanger = computeThreatRisk(destTrack, opponents)

        if (landsSafe) {
            score += 46.0
            if (!isCapture && !reachesHome && !entersBoard && currentDanger > 0) {
                primaryReason = "Escape threat to star"
            } else if (!isCapture && !reachesHome && !entersBoard) {
                primaryReason = "Secure safe star"
            }
        }

        // Escape existing threat
        if (currentDanger > 0 && destDanger == 0) {
            score += 38.0
            if (primaryReason.startsWith("Advance")) primaryReason = "Evade opponent"
        }

        // Penalize walking into danger
        score -= destDanger * 42.0

        // Progress preference (prefer advancing further tokens)
        if (!token.isInYard) {
            score += destStep * 0.65
        }

        // Slight penalty for moving off a safe zone when unsafe alternative exists
        if (srcTrack != null && LudoBoardGeometry.isSafeTrackIndex(srcTrack) && destDanger > 0) {
            score -= 22.0
        }

        return ScoredCandidate(
            tokenId = token.id,
            score = score,
            reason = primaryReason,
            isCapture = isCapture,
            reachesHome = reachesHome,
            entersBoard = entersBoard,
            entersHomeColumn = entersHomeColumn,
            landsSafe = landsSafe,
        )
    }

    /**
     * Hard AI: Performs full board-state evaluation comparing current state vs post-move state.
     * Weighs capture value + bonus turn tempo, progress-weighted threat exposure, hunting
     * opportunities (1-6 steps behind exposed foes), enemy start-spawn risks, and home-lane safety.
     */
    private fun scoreHard(
        player: PlayerState,
        token: Token,
        destStep: Int,
        dice: Int,
        opponents: List<PlayerState>,
    ): ScoredCandidate {
        val srcTrack = token.trackIndex
        val destTrack = trackIndexForStep(token.color, destStep)
        val capturedOpponents = capturedOpponentsAt(destTrack, opponents)
        val isCapture = capturedOpponents.isNotEmpty()
        val reachesHome = destStep == Token.FINISHED_STEP
        val entersBoard = token.isInYard && destStep == 0
        val entersHomeColumn = token.step <= Token.LAST_SHARED_STEP && destStep >= Token.FIRST_HOME_COL_STEP
        val landsSafe = destTrack != null && LudoBoardGeometry.isSafeTrackIndex(destTrack)

        val currentRisk = computeThreatRisk(srcTrack, opponents)
        val destRisk = computeThreatRisk(destTrack, opponents)
        val activePawns = player.activeOnBoardCount

        var score = 0.0
        val tags = mutableListOf<Pair<Double, String>>()

        // 1. High-value Capture (weighted heavily by victim progress + bonus roll tempo)
        if (isCapture) {
            val totalVictimSteps = capturedOpponents.sumOf { it.step.coerceAtLeast(1) }
            val multiBonus = if (capturedOpponents.size > 1) 45.0 else 0.0
            val captureValue = 185.0 + totalVictimSteps * 2.4 + multiBonus + 35.0 // +35 for bonus roll tempo
            score += captureValue
            tags += captureValue to "Capture! (sets back $totalVictimSteps steps)"
        }

        // 2. Finishing a token permanently locks in 1/4 victory + grants bonus roll
        if (reachesHome) {
            val winSoonBonus = if (player.finishedCount == 3) 400.0 else if (player.finishedCount == 2) 60.0 else 0.0
            val homeValue = 165.0 + winSoonBonus + 30.0
            score += homeValue
            tags += homeValue to if (player.finishedCount == 3) "Winning move!" else "Score Home (+turn)"
        }

        // 3. Entering the invulnerable Home Column (permanent safety!)
        if (entersHomeColumn && !reachesHome) {
            val safetyGain = 95.0 + currentRisk * 45.0
            score += safetyGain
            tags += safetyGain to "Lock in home lane"
        }

        // 4. Deploying from yard on 6 (balanced by current board presence)
        if (entersBoard) {
            val deployValue = when (activePawns) {
                0 -> 145.0 // Must deploy to stay in the race
                1 -> 105.0
                2 -> 78.0
                else -> 58.0
            }
            score += deployValue
            tags += deployValue to "Expand presence"
        }

        // 5. Threat delta evaluation (protect high-progress runners!)
        if (!token.isInYard) {
            val progressWeight = 1.0 + (token.step / 56.0) * 1.9
            val avoidedThreat = currentRisk * 36.0 * progressWeight
            val newThreat = destRisk * 42.0 * progressWeight
            val threatDelta = avoidedThreat - newThreat
            score += threatDelta
            if (currentRisk > 0 && destRisk == 0 && !reachesHome && !entersHomeColumn) {
                tags += (avoidedThreat + 10.0) to if (landsSafe) "Escape to safe star" else "Escape threat"
            }
        }

        // 6. Safe zone control (reward safe squares when threatened or advancing mid-board)
        if (landsSafe && !entersBoard) {
            val starBonus = 48.0 + currentRisk * 32.0
            score += starBonus
            tags += starBonus to "Control safe star"
        }

        // 7. Avoid sitting directly on an opponent's start square when they have tokens in yard!
        if (destTrack != null && !landsSafe) {
            // Note: start squares are safe, so check 1..5 steps in front of active enemy start squares
            opponents.forEach { opp ->
                val oppInYard = opp.tokens.count { it.isInYard }
                if (oppInYard > 0) {
                    val distFromOppStart = LudoEngine.forwardTrackDistance(opp.color.startIndex, destTrack)
                    if (distFromOppStart in 1..6) {
                        score -= 10.0 + oppInYard * 3.5
                    }
                }
            }
        }

        // 8. Offensive hunting bonus: moving 1–6 steps behind an exposed opponent token
        if (destTrack != null && destStep <= Token.LAST_SHARED_STEP) {
            var huntScore = 0.0
            opponents.forEach { opp ->
                opp.tokens.filter { it.isOnSharedTrack }.forEach { oppToken ->
                    val oppTrack = oppToken.trackIndex ?: return@forEach
                    if (!LudoBoardGeometry.isSafeTrackIndex(oppTrack)) {
                        val dist = LudoEngine.forwardTrackDistance(destTrack, oppTrack)
                        if (dist in 1..6) {
                            huntScore += 18.0 + oppToken.step * 0.45
                        }
                    }
                }
            }
            if (huntScore > 0.0) {
                score += huntScore
                tags += huntScore to "Stalk exposed foe"
            }
        }

        // 9. Exact home-run approach: reward landing within 1..6 steps of finish
        if (destStep in Token.FIRST_HOME_COL_STEP..Token.LAST_HOME_COL_STEP) {
            score += 24.0 + (destStep - Token.FIRST_HOME_COL_STEP) * 5.0
        }

        // 10. Penalty for leaving a safe square into high danger without reward
        if (srcTrack != null && LudoBoardGeometry.isSafeTrackIndex(srcTrack) && destRisk > 0 && !isCapture) {
            val leaveSafePenalty = 28.0 + (token.step * 0.5)
            score -= leaveSafePenalty
        }

        // 11. General progress incentive & bonus-turn optimization on rolling 6
        if (!token.isInYard) {
            score += destStep * 0.85 + dice * 0.6
        }

        val bestReason = tags.maxByOrNull { it.first }?.second ?: "Strategic advance (+$dice)"

        return ScoredCandidate(
            tokenId = token.id,
            score = score,
            reason = bestReason,
            isCapture = isCapture,
            reachesHome = reachesHome,
            entersBoard = entersBoard,
            entersHomeColumn = entersHomeColumn,
            landsSafe = landsSafe,
        )
    }

    private fun trackIndexForStep(color: PlayerColor, step: Int): Int? =
        if (step in 0..Token.LAST_SHARED_STEP) (color.startIndex + step) % Token.BOARD_TRACK_SIZE else null

    private fun capturedOpponentsAt(destTrack: Int?, opponents: List<PlayerState>): List<Token> {
        if (destTrack == null || LudoBoardGeometry.isSafeTrackIndex(destTrack)) return emptyList()
        return opponents.flatMap { opp -> opp.tokens.filter { it.trackIndex == destTrack } }
    }

    private fun isCaptureAt(destTrack: Int?, opponents: List<PlayerState>): Boolean =
        capturedOpponentsAt(destTrack, opponents).isNotEmpty()

    /**
     * Returns count of opponent tokens within 1..6 steps behind [trackIndex] (0 if null or safe).
     * Each such opponent represents ~1/6 immediate capture probability.
     */
    private fun computeThreatRisk(trackIndex: Int?, opponents: List<PlayerState>): Int {
        if (trackIndex == null || LudoBoardGeometry.isSafeTrackIndex(trackIndex)) return 0
        var threats = 0
        opponents.forEach { opp ->
            opp.tokens.forEach { oppToken ->
                val oppTrack = oppToken.trackIndex
                if (oppTrack != null) {
                    val dist = LudoEngine.forwardTrackDistance(oppTrack, trackIndex)
                    if (dist in 1..6) {
                        threats++
                    }
                }
            }
        }
        return threats
    }
}
