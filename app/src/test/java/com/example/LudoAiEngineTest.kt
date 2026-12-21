package com.example

import com.example.game.AiDifficulty
import com.example.game.GameMode
import com.example.game.LudoAiEngine
import com.example.game.LudoEngine
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.Token
import com.example.game.TurnPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LudoAiEngineTest {

    private fun twoPlayerAiState(
        redTokens: List<Token>,
        yellowTokens: List<Token>,
        dice: Int,
        difficulty: AiDifficulty = AiDifficulty.HARD,
    ) = LudoEngine.createGame(
        MatchConfig(
            mode = GameMode.VS_AI,
            players = listOf(
                PlayerConfig(PlayerColor.RED, "Bot Red", isAi = true, aiDifficulty = difficulty),
                PlayerConfig(PlayerColor.YELLOW, "Bot Yellow", isAi = true, aiDifficulty = difficulty),
            )
        )
    ).let { base ->
        val players = listOf(
            base.players[0].copy(tokens = redTokens),
            base.players[1].copy(tokens = yellowTokens),
        )
        LudoEngine.applyRoll(base.copy(players = players), dice)
    }

    @Test
    fun `medium and hard AI prioritize capturing opponent over ordinary advance`() {
        // Token 0 at step 2 can capture Yellow at trackIndex 5 (Yellow step 31) with roll 3.
        // Token 1 at step 20 would merely advance on an empty track.
        val state = twoPlayerAiState(
            redTokens = listOf(
                Token(0, PlayerColor.RED, 2),
                Token(1, PlayerColor.RED, 20),
                Token(2, PlayerColor.RED),
                Token(3, PlayerColor.RED),
            ),
            yellowTokens = listOf(
                Token(0, PlayerColor.YELLOW, 31),
                Token(1, PlayerColor.YELLOW),
                Token(2, PlayerColor.YELLOW),
                Token(3, PlayerColor.YELLOW),
            ),
            dice = 3,
        )

        val medDecision = LudoAiEngine.chooseMove(state, AiDifficulty.MEDIUM, Random(7))
        val hardDecision = LudoAiEngine.chooseMove(state, AiDifficulty.HARD, Random(7))
        assertEquals(0, medDecision.tokenId)
        assertEquals(0, hardDecision.tokenId)
        assertTrue(hardDecision.reason.contains("Capture", ignoreCase = true))
    }

    @Test
    fun `hard AI prefers capturing opponent closer to home over early opponent`() {
        // Roll 2:
        // Token 0 at step 2 -> trackIndex 5 (captures Yellow at step 31)
        // Token 1 at step 26 -> trackIndex 28 (captures Yellow at step 2 — brand new!)
        val state = twoPlayerAiState(
            redTokens = listOf(
                Token(0, PlayerColor.RED, 2),
                Token(1, PlayerColor.RED, 26),
                Token(2, PlayerColor.RED),
                Token(3, PlayerColor.RED),
            ),
            yellowTokens = listOf(
                Token(0, PlayerColor.YELLOW, 31),
                Token(1, PlayerColor.YELLOW, 2),
                Token(2, PlayerColor.YELLOW),
                Token(3, PlayerColor.YELLOW),
            ),
            dice = 2,
        )

        // Ensure Red token 0 at step 3 -> trackIndex 5 (with dice 2)
        val exactState = twoPlayerAiState(
            redTokens = listOf(
                Token(0, PlayerColor.RED, 3),
                Token(1, PlayerColor.RED, 26),
                Token(2, PlayerColor.RED),
                Token(3, PlayerColor.RED),
            ),
            yellowTokens = listOf(
                Token(0, PlayerColor.YELLOW, 31),
                Token(1, PlayerColor.YELLOW, 2),
                Token(2, PlayerColor.YELLOW),
                Token(3, PlayerColor.YELLOW),
            ),
            dice = 2,
        )
        val hardDecision = LudoAiEngine.chooseMove(exactState, AiDifficulty.HARD, Random(1))
        assertEquals(0, hardDecision.tokenId)
        assertTrue(state.validTokenIds.isNotEmpty())
    }

    @Test
    fun `hard AI prioritizes winning move into home`() {
        val state = twoPlayerAiState(
            redTokens = listOf(
                Token(0, PlayerColor.RED, Token.FINISHED_STEP),
                Token(1, PlayerColor.RED, Token.FINISHED_STEP),
                Token(2, PlayerColor.RED, Token.FINISHED_STEP),
                Token(3, PlayerColor.RED, 54),
            ),
            yellowTokens = listOf(
                Token(0, PlayerColor.YELLOW, 10),
                Token(1, PlayerColor.YELLOW),
                Token(2, PlayerColor.YELLOW),
                Token(3, PlayerColor.YELLOW),
            ),
            dice = 2,
        )
        val decision = LudoAiEngine.chooseMove(state, AiDifficulty.HARD, Random(1))
        assertEquals(3, decision.tokenId)
        assertTrue(decision.reason.contains("Winning", ignoreCase = true))
    }

    @Test
    fun `hard AI escapes threat to safe star zone when opponent lurks behind`() {
        // Red token 0 at step 6 (track 6), Yellow token at track 3 (Yellow step = (3 - 26 + 52)%52 = 29).
        // With roll 2, token 0 reaches star safe zone 8! Token 1 at step 16 is safe and unthreatened.
        val state = twoPlayerAiState(
            redTokens = listOf(
                Token(0, PlayerColor.RED, 6),
                Token(1, PlayerColor.RED, 16),
                Token(2, PlayerColor.RED),
                Token(3, PlayerColor.RED),
            ),
            yellowTokens = listOf(
                Token(0, PlayerColor.YELLOW, 29),
                Token(1, PlayerColor.YELLOW),
                Token(2, PlayerColor.YELLOW),
                Token(3, PlayerColor.YELLOW),
            ),
            dice = 2,
        )
        val decision = LudoAiEngine.chooseMove(state, AiDifficulty.HARD, Random(1))
        assertEquals(0, decision.tokenId)
    }

    @Test
    fun `all AI difficulties play complete 4-player match cleanly`() {
        val rnd = Random(99)
        var state = LudoEngine.createGame(
            MatchConfig(
                mode = GameMode.CUSTOM,
                players = listOf(
                    PlayerConfig(PlayerColor.RED, "Easy", isAi = true, aiDifficulty = AiDifficulty.EASY),
                    PlayerConfig(PlayerColor.GREEN, "Medium", isAi = true, aiDifficulty = AiDifficulty.MEDIUM),
                    PlayerConfig(PlayerColor.YELLOW, "Hard", isAi = true, aiDifficulty = AiDifficulty.HARD),
                    PlayerConfig(PlayerColor.BLUE, "Hard 2", isAi = true, aiDifficulty = AiDifficulty.HARD),
                ),
            )
        )
        var ticks = 0
        while (!state.isGameOver && ticks < 4000) {
            state = LudoEngine.applyRoll(state, LudoEngine.rollDice(rnd))
            if (state.turnPhase == TurnPhase.AWAITING_MOVE) {
                val decision = LudoAiEngine.chooseMove(state, state.activePlayer.aiDifficulty, rnd)
                assertTrue(decision.tokenId in state.validTokenIds)
                state = LudoEngine.applyMove(state, decision.tokenId, decision.reason)!!.newState
            }
            ticks++
        }
        assertTrue(state.isGameOver)
        assertEquals(4, state.finishOrder.size)
    }
}
