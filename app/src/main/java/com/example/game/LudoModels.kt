package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LudoBlueBase
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoBlueLight
import com.example.ui.theme.LudoBlueTint
import com.example.ui.theme.LudoGreenBase
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoGreenLight
import com.example.ui.theme.LudoGreenTint
import com.example.ui.theme.LudoRedBase
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoRedLight
import com.example.ui.theme.LudoRedTint
import com.example.ui.theme.LudoYellowBase
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.LudoYellowLight
import com.example.ui.theme.LudoYellowTint

enum class PlayerColor(
    val displayName: String,
    val startIndex: Int,
    val baseCol: Int,
    val baseRow: Int,
    val baseColor: Color,
    val lightColor: Color,
    val darkColor: Color,
    val tintColor: Color,
) {
    RED(
        displayName = "Red",
        startIndex = 0,
        baseCol = 0,
        baseRow = 9,
        baseColor = LudoRedBase,
        lightColor = LudoRedLight,
        darkColor = LudoRedDark,
        tintColor = LudoRedTint,
    ),
    GREEN(
        displayName = "Green",
        startIndex = 13,
        baseCol = 0,
        baseRow = 0,
        baseColor = LudoGreenBase,
        lightColor = LudoGreenLight,
        darkColor = LudoGreenDark,
        tintColor = LudoGreenTint,
    ),
    YELLOW(
        displayName = "Yellow",
        startIndex = 26,
        baseCol = 9,
        baseRow = 0,
        baseColor = LudoYellowBase,
        lightColor = LudoYellowLight,
        darkColor = LudoYellowDark,
        tintColor = LudoYellowTint,
    ),
    BLUE(
        displayName = "Blue",
        startIndex = 39,
        baseCol = 9,
        baseRow = 9,
        baseColor = LudoBlueBase,
        lightColor = LudoBlueLight,
        darkColor = LudoBlueDark,
        tintColor = LudoBlueTint,
    );

    companion object {
        fun forPlayerCount(count: Int): List<PlayerColor> = when (count) {
            2 -> listOf(RED, YELLOW)
            3 -> listOf(RED, GREEN, YELLOW)
            else -> listOf(RED, GREEN, YELLOW, BLUE)
        }
    }
}

enum class AiDifficulty(
    val displayName: String,
    val subtitle: String,
    val badge: String,
    val thinkDelayMs: Long,
) {
    EASY(
        displayName = "Easy",
        subtitle = "Relaxed play with occasional mistakes",
        badge = "Casual",
        thinkDelayMs = 450L,
    ),
    MEDIUM(
        displayName = "Medium",
        subtitle = "Hunts captures, reaches home & safe stars",
        badge = "Tactical",
        thinkDelayMs = 600L,
    ),
    HARD(
        displayName = "Hard",
        subtitle = "Evaluates threats, tempo & board control",
        badge = "Master",
        thinkDelayMs = 760L,
    ),
}

enum class GameMode(val displayName: String, val subtitle: String) {
    VS_AI("Vs Computer", "Challenge intelligent AI opponents"),
    LOCAL_PVP("Pass & Play", "2–4 friends on this device"),
    CUSTOM("Custom Mix", "Mix humans & AI difficulty per seat"),
    ROOM_LOBBY("Room Lobby", "Shareable code & multiplayer lobby"),
}

enum class TurnPhase {
    ROLLING,
    AWAITING_ROLL,
    AWAITING_MOVE,
    ANIMATING,
    GAME_OVER,
}

data class Token(
    val id: Int, // 0..3 per player
    val color: PlayerColor,
    val step: Int = HOME_YARD_STEP, // -1 = yard, 0..50 = shared track, 51..55 = home col, 56 = finished
) {
    val isInYard: Boolean get() = step == HOME_YARD_STEP
    val isOnSharedTrack: Boolean get() = step in 0..50
    val isInHomeColumn: Boolean get() = step in 51..55
    val isFinished: Boolean get() = step == FINISHED_STEP

    val trackIndex: Int?
        get() = if (isOnSharedTrack) (color.startIndex + step) % BOARD_TRACK_SIZE else null

    companion object {
        const val HOME_YARD_STEP = -1
        const val LAST_SHARED_STEP = 50
        const val FIRST_HOME_COL_STEP = 51
        const val LAST_HOME_COL_STEP = 55
        const val FINISHED_STEP = 56
        const val BOARD_TRACK_SIZE = 52
    }
}

data class PlayerConfig(
    val color: PlayerColor,
    val name: String,
    val isAi: Boolean,
    val aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
)

data class PlayerState(
    val color: PlayerColor,
    val name: String,
    val isAi: Boolean,
    val aiDifficulty: AiDifficulty,
    val tokens: List<Token> = List(4) { Token(id = it, color = color) },
    val rank: Int? = null,
    val captures: Int = 0,
    val sixesRolled: Int = 0,
    val timesCaptured: Int = 0,
    val totalStepsMoved: Int = 0,
) {
    val finishedCount: Int get() = tokens.count { it.isFinished }
    val activeOnBoardCount: Int get() = tokens.count { !it.isInYard && !it.isFinished }
    val hasWon: Boolean get() = finishedCount == 4
}

data class GameRules(
    val forfeitOnTripleSix: Boolean = true,
    val bonusTurnOnCapture: Boolean = true,
    val bonusTurnOnHome: Boolean = true,
    val showAiReasoning: Boolean = true,
    val autoMoveSingleOption: Boolean = false,
)

data class MoveEvent(
    val moveNumber: Int,
    val playerColor: PlayerColor,
    val playerName: String,
    val isAi: Boolean,
    val aiDifficulty: AiDifficulty?,
    val diceValue: Int,
    val tokenId: Int?,
    val summary: String,
    val detail: String,
    val isCapture: Boolean = false,
    val isHomeEntry: Boolean = false,
    val isSixBonus: Boolean = false,
    val isSafeZone: Boolean = false,
    val isForfeit: Boolean = false,
    val aiReason: String? = null,
)

data class MoveResolution(
    val newState: GameState,
    val movedColor: PlayerColor,
    val tokenId: Int,
    val fromStep: Int,
    val toStep: Int,
    val capturedTokens: List<Pair<PlayerColor, Int>> = emptyList(),
    val reachedHome: Boolean = false,
    val landedSafe: Boolean = false,
    val grantsBonusTurn: Boolean = false,
    val winnerRankAssigned: Int? = null,
    val event: MoveEvent,
)

data class MatchConfig(
    val mode: GameMode,
    val players: List<PlayerConfig>,
    val rules: GameRules = GameRules(),
    val roomCode: String? = null,
)

data class GameState(
    val config: MatchConfig,
    val players: List<PlayerState>,
    val activePlayerIndex: Int = 0,
    val turnPhase: TurnPhase = TurnPhase.AWAITING_ROLL,
    val diceValue: Int? = null,
    val consecutiveSixes: Int = 0,
    val validTokenIds: List<Int> = emptyList(),
    val history: List<MoveEvent> = emptyList(),
    val turnCount: Int = 1,
    val finishOrder: List<PlayerColor> = emptyList(),
    val statusBanner: String = "",
    val lastAiInsight: String? = null,
    val isPaused: Boolean = false,
    val lastRollTokenId: Int = 0, // Monotonic counter to trigger dice animations
) {
    val activePlayer: PlayerState get() = players[activePlayerIndex]
    val winner: PlayerState? get() = finishOrder.firstOrNull()?.let { color -> players.firstOrNull { it.color == color } }
    val isGameOver: Boolean get() = turnPhase == TurnPhase.GAME_OVER
}
