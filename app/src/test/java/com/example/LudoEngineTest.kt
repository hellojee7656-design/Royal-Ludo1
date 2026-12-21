package com.example

import com.example.game.AiDifficulty
import com.example.game.GameMode
import com.example.game.GameRules
import com.example.game.LudoBoardGeometry
import com.example.game.LudoEngine
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.Token
import com.example.game.TurnPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LudoEngineTest {

    private fun makeMatch(count: Int, rules: GameRules = GameRules()) = LudoEngine.createGame(
        MatchConfig(
            mode = GameMode.LOCAL_PVP,
            players = PlayerColor.forPlayerCount(count).mapIndexed { i, c ->
                PlayerConfig(color = c, name = "P${i + 1}", isAi = false, aiDifficulty = AiDifficulty.MEDIUM)
            },
            rules = rules,
        )
    )

    @Test
    fun `board geometry has 52 unique shared track squares and 8 safe zones`() {
        assertEquals(52, LudoBoardGeometry.sharedTrackCells.size)
        assertEquals(52, LudoBoardGeometry.sharedTrackCells.toSet().size)
        assertEquals(8, LudoBoardGeometry.safeTrackIndices.size)
        assertTrue(LudoBoardGeometry.isSafeTrackIndex(0))
        assertTrue(LudoBoardGeometry.isSafeTrackIndex(8))
        assertTrue(LudoBoardGeometry.isSafeTrackIndex(13))
        assertTrue(LudoBoardGeometry.isSafeTrackIndex(21))
        assertTrue(LudoBoardGeometry.isSafeTrackIndex(26))
        assertTrue(LudoBoardGeometry.isSafeTrackIndex(34))
        assertTrue(LudoBoardGeometry.isSafeTrackIndex(39))
        assertTrue(LudoBoardGeometry.isSafeTrackIndex(47))
    }

    @Test
    fun `game modes create correct seats for 2 3 and 4 players`() {
        assertEquals(listOf(PlayerColor.RED, PlayerColor.YELLOW), makeMatch(2).players.map { it.color })
        assertEquals(listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW), makeMatch(3).players.map { it.color })
        assertEquals(listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE), makeMatch(4).players.map { it.color })
    }

    @Test
    fun `need six to exit yard and non-six skips turn`() {
        val state = makeMatch(2)
        val afterFive = LudoEngine.applyRoll(state, 5)
        assertEquals(TurnPhase.AWAITING_ROLL, afterFive.turnPhase)
        assertEquals(PlayerColor.YELLOW, afterFive.activePlayer.color)
        assertTrue(afterFive.history.isNotEmpty())

        val afterSix = LudoEngine.applyRoll(state, 6)
        assertEquals(TurnPhase.AWAITING_MOVE, afterSix.turnPhase)
        assertEquals(listOf(0, 1, 2, 3), afterSix.validTokenIds)

        val res = LudoEngine.applyMove(afterSix, 0)!!
        assertEquals(0, res.toStep)
        assertTrue(res.grantsBonusTurn)
        assertEquals(PlayerColor.RED, res.newState.activePlayer.color)
    }

    @Test
    fun `capturing opponent on unsafe square sends victim home and grants bonus turn`() {
        val base = makeMatch(2)
        val red = base.players[0].copy(
            tokens = listOf(Token(0, PlayerColor.RED, step = 2), Token(1, PlayerColor.RED), Token(2, PlayerColor.RED), Token(3, PlayerColor.RED))
        )
        // Red trackIndex at step 5 = 5. Yellow startIndex=26 -> trackIndex 5 when step = (5 - 26 + 52) % 52 = 31.
        val yellow = base.players[1].copy(
            tokens = listOf(Token(0, PlayerColor.YELLOW, step = 31), Token(1, PlayerColor.YELLOW), Token(2, PlayerColor.YELLOW), Token(3, PlayerColor.YELLOW))
        )
        val rigged = base.copy(players = listOf(red, yellow))
        val rolled = LudoEngine.applyRoll(rigged, 3)
        val res = LudoEngine.applyMove(rolled, 0)!!

        assertEquals(listOf(PlayerColor.YELLOW to 0), res.capturedTokens)
        assertTrue(res.grantsBonusTurn)
        assertEquals(PlayerColor.RED, res.newState.activePlayer.color)
        assertEquals(Token.HOME_YARD_STEP, res.newState.players[1].tokens[0].step)
        assertEquals(1, res.newState.players[0].captures)
    }

    @Test
    fun `safe star square protects opponent from capture`() {
        val base = makeMatch(2)
        val red = base.players[0].copy(
            tokens = listOf(Token(0, PlayerColor.RED, step = 5), Token(1, PlayerColor.RED), Token(2, PlayerColor.RED), Token(3, PlayerColor.RED))
        )
        // Red step 8 = trackIndex 8 (star safe zone). Yellow trackIndex 8 is step = (8 - 26 + 52) % 52 = 34.
        val yellow = base.players[1].copy(
            tokens = listOf(Token(0, PlayerColor.YELLOW, step = 34), Token(1, PlayerColor.YELLOW), Token(2, PlayerColor.YELLOW), Token(3, PlayerColor.YELLOW))
        )
        val rigged = base.copy(players = listOf(red, yellow))
        val rolled = LudoEngine.applyRoll(rigged, 3)
        val res = LudoEngine.applyMove(rolled, 0)!!

        assertTrue(res.landedSafe)
        assertTrue(res.capturedTokens.isEmpty())
        assertEquals(34, res.newState.players[1].tokens[0].step)
        assertFalse(res.grantsBonusTurn)
    }

    @Test
    fun `exact roll required to reach home`() {
        val base = makeMatch(2)
        val red = base.players[0].copy(
            tokens = listOf(Token(0, PlayerColor.RED, step = 53), Token(1, PlayerColor.RED), Token(2, PlayerColor.RED), Token(3, PlayerColor.RED))
        )
        val state = base.copy(players = listOf(red, base.players[1]))
        assertTrue(LudoEngine.getValidTokenIds(red, 4).isEmpty())
        assertEquals(listOf(0), LudoEngine.getValidTokenIds(red, 3))

        val rolled = LudoEngine.applyRoll(state, 3)
        val res = LudoEngine.applyMove(rolled, 0)!!
        assertTrue(res.reachedHome)
        assertEquals(Token.FINISHED_STEP, res.newState.players[0].tokens[0].step)
    }

    @Test
    fun `triple six forfeit rule skips turn on third consecutive six`() {
        val state = makeMatch(2, rules = GameRules(forfeitOnTripleSix = true)).copy(consecutiveSixes = 2)
        val afterThird = LudoEngine.applyRoll(state, 6)
        assertEquals(TurnPhase.AWAITING_ROLL, afterThird.turnPhase)
        assertEquals(PlayerColor.YELLOW, afterThird.activePlayer.color)
        assertEquals(0, afterThird.consecutiveSixes)
        assertTrue(afterThird.history.first().isForfeit)
    }

    @Test
    fun `completing all four tokens wins match and ranks players`() {
        val base = makeMatch(2)
        val red = base.players[0].copy(
            tokens = listOf(
                Token(0, PlayerColor.RED, Token.FINISHED_STEP),
                Token(1, PlayerColor.RED, Token.FINISHED_STEP),
                Token(2, PlayerColor.RED, Token.FINISHED_STEP),
                Token(3, PlayerColor.RED, 54),
            )
        )
        val rigged = base.copy(players = listOf(red, base.players[1]))
        val rolled = LudoEngine.applyRoll(rigged, 2)
        val res = LudoEngine.applyMove(rolled, 3)!!

        assertTrue(res.newState.isGameOver)
        assertEquals(PlayerColor.RED, res.newState.winner?.color)
        assertEquals(listOf(PlayerColor.RED, PlayerColor.YELLOW), res.newState.finishOrder)
        assertNotNull(res.newState.players[0].rank)
        assertEquals(1, res.newState.players[0].rank)
        assertEquals(2, res.newState.players[1].rank)
    }

    @Test
    fun `simulated full 4-player game always finishes cleanly`() {
        val rnd = Random(1234)
        var state = makeMatch(4)
        var steps = 0
        while (!state.isGameOver && steps < 4000) {
            val roll = LudoEngine.rollDice(rnd)
            state = LudoEngine.applyRoll(state, roll)
            if (state.turnPhase == TurnPhase.AWAITING_MOVE) {
                val moveToken = state.validTokenIds[rnd.nextInt(state.validTokenIds.size)]
                val res = LudoEngine.applyMove(state, moveToken)!!
                state = res.newState
            }
            steps++
        }
        assertTrue("Game should finish within 4000 steps (stopped at $steps)", state.isGameOver)
        assertEquals(4, state.finishOrder.size)
    }
}
