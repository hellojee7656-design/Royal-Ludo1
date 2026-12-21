package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffects
import com.example.game.AiDifficulty
import com.example.game.BoardPoint
import com.example.game.GameMode
import com.example.game.GameRules
import com.example.game.GameState
import com.example.game.LudoAiEngine
import com.example.game.LudoBoardGeometry
import com.example.game.LudoEngine
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.Token
import com.example.game.TurnPhase
import com.example.multiplayer.LocalRoomLobbyRepository
import com.example.multiplayer.OnlineMatchRepository
import com.example.multiplayer.RoomInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class AppScreen {
    HOME,
    SETUP,
    LOBBY,
    GAME,
}

data class TokenVisualAnim(
    val color: PlayerColor,
    val tokenId: Int,
    val position: BoardPoint,
    val hopElevation: Float, // 0..1 parabolic hop lift
    val isCapturingFlight: Boolean = false,
)

data class CaptureBurst(
    val id: Long,
    val position: BoardPoint,
    val color: PlayerColor,
    val progress: Float, // 0..1
)

data class LudoUiState(
    val screen: AppScreen = AppScreen.HOME,
    val gameState: GameState? = null,
    val isRollingAnim: Boolean = false,
    val displayDiceFace: Int = 6,
    val tokenAnims: Map<Pair<PlayerColor, Int>, TokenVisualAnim> = emptyMap(),
    val captureBurst: CaptureBurst? = null,
    val soundEnabled: Boolean = true,
    val showHistorySheet: Boolean = false,
    val showRulesSheet: Boolean = false,
    val aiDifficultyGlobal: AiDifficulty = AiDifficulty.MEDIUM,
    val setupPlayerCount: Int = 4,
    val setupMode: GameMode = GameMode.VS_AI,
    val setupSeats: List<PlayerConfig> = defaultSeats(4, GameMode.VS_AI, AiDifficulty.MEDIUM),
    val setupRules: GameRules = GameRules(),
    val activeRoom: RoomInfo? = null,
    val lobbyError: String? = null,
    val toastMessage: String? = null,
    val hasActiveMatch: Boolean = false,
)

private fun defaultSeats(
    playerCount: Int,
    mode: GameMode,
    aiDifficulty: AiDifficulty,
): List<PlayerConfig> {
    val colors = PlayerColor.forPlayerCount(playerCount)
    return colors.mapIndexed { idx, color ->
        val isAi = when (mode) {
            GameMode.VS_AI -> idx != 0
            GameMode.LOCAL_PVP -> false
            GameMode.CUSTOM -> idx >= 2
            GameMode.ROOM_LOBBY -> idx != 0
        }
        val name = when {
            idx == 0 && mode == GameMode.VS_AI -> "You"
            isAi -> "AI ${color.displayName}"
            else -> "Player ${idx + 1}"
        }
        PlayerConfig(
            color = color,
            name = name,
            isAi = isAi,
            aiDifficulty = aiDifficulty,
        )
    }
}

class LudoViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("royal_ludo_prefs", Context.MODE_PRIVATE)
    private val soundEffects = SoundEffects(initialEnabled = prefs.getBoolean(KEY_SOUND, true))
    private val roomRepository: OnlineMatchRepository = LocalRoomLobbyRepository()

    private val _uiState = MutableStateFlow(
        LudoUiState(
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            aiDifficultyGlobal = AiDifficulty.entries.getOrNull(prefs.getInt(KEY_AI_DIFF, 1))
                ?: AiDifficulty.MEDIUM,
        )
    )
    val uiState: StateFlow<LudoUiState> = _uiState.asStateFlow()

    private var turnLoopJob: Job? = null
    private var toastJob: Job? = null
    private var lastConfig: MatchConfig? = null
    private var burstSeq = 0L

    init {
        viewModelScope.launch {
            roomRepository.activeRoom.collect { room ->
                _uiState.update { it.copy(activeRoom = room) }
            }
        }
    }

    // --- Navigation ---

    fun navigateTo(screen: AppScreen) {
        soundEffects.playUiTap()
        _uiState.update { it.copy(screen = screen, lobbyError = null) }
    }

    fun navigateBack() {
        val current = _uiState.value.screen
        when (current) {
            AppScreen.HOME -> Unit
            AppScreen.SETUP, AppScreen.LOBBY -> navigateTo(AppScreen.HOME)
            AppScreen.GAME -> {
                turnLoopJob?.cancel()
                _uiState.update { state ->
                    state.copy(
                        screen = AppScreen.HOME,
                        gameState = state.gameState?.copy(isPaused = true),
                    )
                }
            }
        }
    }

    fun openSetup(mode: GameMode, playerCount: Int = _uiState.value.setupPlayerCount) {
        soundEffects.playUiTap()
        val diff = _uiState.value.aiDifficultyGlobal
        _uiState.update {
            it.copy(
                screen = AppScreen.SETUP,
                setupMode = mode,
                setupPlayerCount = playerCount,
                setupSeats = defaultSeats(playerCount, mode, diff),
            )
        }
    }

    fun startQuickPlayVsAi(difficulty: AiDifficulty = _uiState.value.aiDifficultyGlobal, playerCount: Int = 4) {
        soundEffects.playUiTap()
        setGlobalAiDifficulty(difficulty)
        val config = MatchConfig(
            mode = GameMode.VS_AI,
            players = defaultSeats(playerCount, GameMode.VS_AI, difficulty),
            rules = _uiState.value.setupRules,
        )
        launchMatch(config)
    }

    fun startSetupMatch() {
        soundEffects.playUiTap()
        val s = _uiState.value
        val config = MatchConfig(
            mode = s.setupMode,
            players = s.setupSeats,
            rules = s.setupRules,
        )
        launchMatch(config)
    }

    fun resumeActiveMatch() {
        soundEffects.playUiTap()
        val g = _uiState.value.gameState ?: return
        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                gameState = g.copy(isPaused = false),
            )
        }
        scheduleAiTurnIfNeeded()
    }

    private fun launchMatch(config: MatchConfig) {
        turnLoopJob?.cancel()
        lastConfig = config
        val initial = LudoEngine.createGame(config)
        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                gameState = initial,
                isRollingAnim = false,
                displayDiceFace = 6,
                tokenAnims = emptyMap(),
                captureBurst = null,
                showHistorySheet = false,
                hasActiveMatch = true,
            )
        }
        scheduleAiTurnIfNeeded()
    }

    // --- Setup Controls ---

    fun setGlobalAiDifficulty(difficulty: AiDifficulty) {
        prefs.edit().putInt(KEY_AI_DIFF, difficulty.ordinal).apply()
        _uiState.update { s ->
            s.copy(
                aiDifficultyGlobal = difficulty,
                setupSeats = s.setupSeats.map { seat ->
                    if (seat.isAi) seat.copy(aiDifficulty = difficulty) else seat
                },
            )
        }
    }

    fun setSetupPlayerCount(count: Int) {
        soundEffects.playUiTap()
        val clamped = count.coerceIn(2, 4)
        _uiState.update { s ->
            s.copy(
                setupPlayerCount = clamped,
                setupSeats = defaultSeats(clamped, s.setupMode, s.aiDifficultyGlobal),
            )
        }
    }

    fun setSetupMode(mode: GameMode) {
        soundEffects.playUiTap()
        _uiState.update { s ->
            s.copy(
                setupMode = mode,
                setupSeats = defaultSeats(s.setupPlayerCount, mode, s.aiDifficultyGlobal),
            )
        }
    }

    fun updateSetupSeat(color: PlayerColor, name: String, isAi: Boolean, difficulty: AiDifficulty) {
        _uiState.update { s ->
            s.copy(
                setupSeats = s.setupSeats.map { seat ->
                    if (seat.color == color) {
                        seat.copy(
                            name = name.take(14),
                            isAi = isAi,
                            aiDifficulty = difficulty,
                        )
                    } else seat
                }
            )
        }
    }

    fun updateRules(transform: (GameRules) -> GameRules) {
        _uiState.update { s ->
            val updatedRules = transform(s.setupRules)
            s.copy(
                setupRules = updatedRules,
                gameState = s.gameState?.copy(
                    config = s.gameState.config.copy(rules = updatedRules)
                ),
            )
        }
    }

    /** Allows live switching of AI opponent difficulty directly from Pause menu. */
    fun setInGameAiDifficulty(difficulty: AiDifficulty) {
        soundEffects.playUiTap()
        setGlobalAiDifficulty(difficulty)
        _uiState.update { s ->
            val g = s.gameState ?: return@update s
            val updatedPlayers = g.players.map { p ->
                if (p.isAi) p.copy(aiDifficulty = difficulty) else p
            }
            val updatedConfig = g.config.copy(
                players = g.config.players.map { p ->
                    if (p.isAi) p.copy(aiDifficulty = difficulty) else p
                }
            )
            lastConfig = updatedConfig
            s.copy(
                gameState = g.copy(players = updatedPlayers, config = updatedConfig)
            )
        }
        showToast("AI opponents set to ${difficulty.displayName}")
    }

    // --- Room Lobby ---

    fun createLobbyRoom(hostName: String, maxPlayers: Int) {
        soundEffects.playUiTap()
        viewModelScope.launch {
            roomRepository.createRoom(hostName, maxPlayers, _uiState.value.aiDifficultyGlobal)
            _uiState.update { it.copy(lobbyError = null) }
            showToast("Room created! Share code with friends")
        }
    }

    fun joinLobbyRoom(code: String, playerName: String) {
        soundEffects.playUiTap()
        viewModelScope.launch {
            val result = roomRepository.joinRoom(code, playerName)
            result.onSuccess {
                _uiState.update { it.copy(lobbyError = null) }
                showToast("Joined room ${it.code}")
            }.onFailure { err ->
                _uiState.update { it.copy(lobbyError = err.message ?: "Invalid room code") }
            }
        }
    }

    fun updateLobbySeat(color: PlayerColor, isAi: Boolean, difficulty: AiDifficulty, name: String) {
        viewModelScope.launch {
            roomRepository.updateParticipant(color, isAi, difficulty, name)
        }
    }

    fun updateLobbyPlayerCount(count: Int) {
        viewModelScope.launch {
            roomRepository.updatePlayerCount(count)
        }
    }

    fun leaveLobbyRoom() {
        soundEffects.playUiTap()
        viewModelScope.launch {
            roomRepository.leaveRoom()
            _uiState.update { it.copy(lobbyError = null) }
        }
    }

    fun startLobbyMatch() {
        val room = _uiState.value.activeRoom ?: return
        soundEffects.playUiTap()
        launchMatch(room.toMatchConfig())
    }

    // --- Gameplay Actions ---

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        soundEffects.isEnabled = next
        prefs.edit().putBoolean(KEY_SOUND, next).apply()
        _uiState.update { it.copy(soundEnabled = next) }
        if (next) soundEffects.playUiTap()
    }

    fun setHistorySheetVisible(visible: Boolean) {
        if (visible) soundEffects.playUiTap()
        _uiState.update { it.copy(showHistorySheet = visible) }
    }

    fun setRulesSheetVisible(visible: Boolean) {
        if (visible) soundEffects.playUiTap()
        _uiState.update { it.copy(showRulesSheet = visible) }
    }

    fun pauseGame() {
        soundEffects.playUiTap()
        turnLoopJob?.cancel()
        _uiState.update { s ->
            s.copy(gameState = s.gameState?.copy(isPaused = true))
        }
    }

    fun resumeGame() {
        soundEffects.playUiTap()
        _uiState.update { s ->
            s.copy(gameState = s.gameState?.copy(isPaused = false))
        }
        scheduleAiTurnIfNeeded()
    }

    fun restartMatch() {
        soundEffects.playUiTap()
        val cfg = lastConfig ?: _uiState.value.gameState?.config ?: return
        launchMatch(cfg)
    }

    fun onUserRollDice() {
        val s = _uiState.value
        val g = s.gameState ?: return
        if (g.isPaused || g.isGameOver || s.isRollingAnim) return
        if (g.activePlayer.isAi) return
        if (g.turnPhase != TurnPhase.AWAITING_ROLL) return
        executeRollFlow()
    }

    fun onUserSelectToken(color: PlayerColor, tokenId: Int) {
        val s = _uiState.value
        val g = s.gameState ?: return
        if (g.isPaused || g.isGameOver || s.isRollingAnim) return
        if (g.activePlayer.isAi) return
        if (g.turnPhase != TurnPhase.AWAITING_MOVE) return
        if (g.activePlayer.color != color) return
        if (tokenId !in g.validTokenIds) return
        executeMoveFlow(tokenId, aiReason = null)
    }

    private fun executeRollFlow() {
        turnLoopJob?.cancel()
        turnLoopJob = viewModelScope.launch {
            val startState = _uiState.value.gameState ?: return@launch
            if (startState.isPaused || startState.isGameOver) return@launch

            val finalRoll = LudoEngine.rollDice()
            soundEffects.playDiceRoll()
            _uiState.update {
                it.copy(
                    isRollingAnim = true,
                    gameState = it.gameState?.copy(turnPhase = TurnPhase.ROLLING),
                )
            }

            // Crisp tumbling face flicker (420ms)
            repeat(7) {
                delay(56L)
                _uiState.update { s -> s.copy(displayDiceFace = Random.nextInt(1, 7)) }
            }

            val currentBeforeApply = _uiState.value.gameState ?: return@launch
            val rolledState = LudoEngine.applyRoll(currentBeforeApply, finalRoll)

            _uiState.update {
                it.copy(
                    isRollingAnim = false,
                    displayDiceFace = finalRoll,
                    gameState = rolledState,
                )
            }

            if (finalRoll == 6) {
                soundEffects.playSixBonus()
            }

            // If no valid move or triple-6 forfeit, briefly toast and keep AI moving
            if (rolledState.turnPhase == TurnPhase.AWAITING_ROLL) {
                if (finalRoll == 6 && rolledState.history.firstOrNull()?.isForfeit == true) {
                    showToast("Three 6s in a row — turn forfeited!")
                }
                delay(650L)
                scheduleAiTurnIfNeeded()
                return@launch
            }

            // Check AI move or single-option auto-move
            val active = rolledState.activePlayer
            if (active.isAi) {
                delay(active.aiDifficulty.thinkDelayMs)
                val decision = LudoAiEngine.chooseMove(rolledState, active.aiDifficulty)
                executeMoveFlow(decision.tokenId, aiReason = decision.reason)
            } else if (rolledState.config.rules.autoMoveSingleOption && rolledState.validTokenIds.size == 1) {
                delay(280L)
                executeMoveFlow(rolledState.validTokenIds.first(), aiReason = null)
            }
        }
    }

    private fun executeMoveFlow(tokenId: Int, aiReason: String?) {
        turnLoopJob?.cancel()
        turnLoopJob = viewModelScope.launch {
            val preMove = _uiState.value.gameState ?: return@launch
            if (preMove.isPaused || preMove.isGameOver) return@launch

            val resolution = LudoEngine.applyMove(preMove, tokenId, aiReason) ?: return@launch
            _uiState.update {
                it.copy(gameState = preMove.copy(turnPhase = TurnPhase.ANIMATING, validTokenIds = emptyList()))
            }

            // Step-by-step parabolic hop animation along the board!
            val path = LudoBoardGeometry.buildHopPath(
                color = resolution.movedColor,
                tokenId = tokenId,
                fromStep = resolution.fromStep,
                toStep = resolution.toStep,
            )
            var currentPos = LudoBoardGeometry.tokenBoardPoint(
                resolution.movedColor,
                tokenId,
                resolution.fromStep,
            )
            for ((stepIdx, targetPos) in path.withIndex()) {
                soundEffects.playTokenHop(stepIdx)
                val frames = if (resolution.fromStep == Token.HOME_YARD_STEP) 10 else 6
                val stepMs = if (resolution.fromStep == Token.HOME_YARD_STEP) 18L else 17L
                for (f in 1..frames) {
                    val t = f.toFloat() / frames
                    val pos = BoardPoint(
                        col = currentPos.col + (targetPos.col - currentPos.col) * t,
                        row = currentPos.row + (targetPos.row - currentPos.row) * t,
                    )
                    val lift = kotlin.math.sin(t * Math.PI).toFloat()
                    _uiState.update { s ->
                        s.copy(
                            tokenAnims = s.tokenAnims + (
                                (resolution.movedColor to tokenId) to TokenVisualAnim(
                                    color = resolution.movedColor,
                                    tokenId = tokenId,
                                    position = pos,
                                    hopElevation = lift,
                                )
                            )
                        )
                    }
                    delay(stepMs)
                }
                currentPos = targetPos
            }

            // If capture occurred: burst shockwave + fly victim token back to yard!
            if (resolution.capturedTokens.isNotEmpty()) {
                soundEffects.playCapture()
                showToast("CAPTURE! Sent ${resolution.capturedTokens.first().first.displayName} home!")
                val burstId = ++burstSeq
                val hitPoint = currentPos
                val victimsStart = resolution.capturedTokens.map { (vColor, vId) ->
                    val origToken = preMove.players.first { it.color == vColor }.tokens.first { it.id == vId }
                    Triple(
                        vColor,
                        vId,
                        LudoBoardGeometry.tokenBoardPoint(vColor, vId, origToken.step) to
                            LudoBoardGeometry.tokenBoardPoint(vColor, vId, Token.HOME_YARD_STEP),
                    )
                }

                val frames = 14
                for (f in 1..frames) {
                    val t = f.toFloat() / frames
                    val updates = mutableMapOf<Pair<PlayerColor, Int>, TokenVisualAnim>()
                    for ((vColor, vId, endpoints) in victimsStart) {
                        val (startPt, endPt) = endpoints
                        val pos = BoardPoint(
                            col = startPt.col + (endPt.col - startPt.col) * t,
                            row = startPt.row + (endPt.row - startPt.row) * t,
                        )
                        updates[vColor to vId] = TokenVisualAnim(
                            color = vColor,
                            tokenId = vId,
                            position = pos,
                            hopElevation = kotlin.math.sin(t * Math.PI).toFloat() * 1.4f,
                            isCapturingFlight = true,
                        )
                    }
                    _uiState.update { s ->
                        s.copy(
                            tokenAnims = s.tokenAnims + updates,
                            captureBurst = CaptureBurst(
                                id = burstId,
                                position = hitPoint,
                                color = resolution.capturedTokens.first().first,
                                progress = t,
                            ),
                        )
                    }
                    delay(18L)
                }
            } else if (resolution.reachedHome) {
                soundEffects.playHomeArrival()
                showToast("${resolution.movedColor.displayName} scored Home!")
            } else if (resolution.landedSafe) {
                soundEffects.playSafeZone()
            }

            // Commit final state & clear temporary animations
            _uiState.update { s ->
                s.copy(
                    gameState = resolution.newState,
                    tokenAnims = emptyMap(),
                    captureBurst = null,
                )
            }

            if (resolution.newState.isGameOver) {
                soundEffects.playVictory()
            } else {
                delay(if (resolution.grantsBonusTurn) 260L else 320L)
                scheduleAiTurnIfNeeded()
            }
        }
    }

    private fun scheduleAiTurnIfNeeded() {
        val s = _uiState.value
        val g = s.gameState ?: return
        if (s.screen != AppScreen.GAME || g.isPaused || g.isGameOver) return
        if (!g.activePlayer.isAi) return
        if (g.turnPhase == TurnPhase.AWAITING_ROLL) {
            turnLoopJob?.cancel()
            turnLoopJob = viewModelScope.launch {
                delay(520L)
                val check = _uiState.value.gameState ?: return@launch
                if (!check.isPaused && !check.isGameOver && check.activePlayer.isAi &&
                    check.turnPhase == TurnPhase.AWAITING_ROLL
                ) {
                    executeRollFlow()
                }
            }
        } else if (g.turnPhase == TurnPhase.AWAITING_MOVE) {
            turnLoopJob?.cancel()
            turnLoopJob = viewModelScope.launch {
                delay(g.activePlayer.aiDifficulty.thinkDelayMs)
                val check = _uiState.value.gameState ?: return@launch
                if (!check.isPaused && !check.isGameOver && check.activePlayer.isAi &&
                    check.turnPhase == TurnPhase.AWAITING_MOVE
                ) {
                    val decision = LudoAiEngine.chooseMove(check, check.activePlayer.aiDifficulty)
                    executeMoveFlow(decision.tokenId, aiReason = decision.reason)
                }
            }
        }
    }

    private fun showToast(message: String) {
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            _uiState.update { it.copy(toastMessage = message) }
            delay(2200L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    companion object {
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_AI_DIFF = "ai_difficulty_global"
    }
}
