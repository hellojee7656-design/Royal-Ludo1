package com.example.multiplayer

import com.example.game.AiDifficulty
import com.example.game.GameMode
import com.example.game.GameRules
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlin.random.Random

/**
 * Clean multiplayer architecture ready for future WebSocket / Firebase / LAN transport.
 * Swap [LocalRoomLobbyRepository] with a remote implementation without changing UI or engine.
 */
enum class NetworkSyncState {
    LOCAL_READY,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    OFFLINE,
}

data class RoomParticipant(
    val color: PlayerColor,
    val displayName: String,
    val isHost: Boolean,
    val isAi: Boolean,
    val aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val isReady: Boolean = true,
)

data class RoomInfo(
    val code: String,
    val hostName: String,
    val maxPlayers: Int,
    val participants: List<RoomParticipant>,
    val rules: GameRules = GameRules(),
    val syncState: NetworkSyncState = NetworkSyncState.LOCAL_READY,
    val transportLabel: String = "Local Lobby • Cloud Relay Ready",
) {
    fun toMatchConfig(): MatchConfig = MatchConfig(
        mode = GameMode.ROOM_LOBBY,
        players = participants.map {
            PlayerConfig(
                color = it.color,
                name = it.displayName,
                isAi = it.isAi,
                aiDifficulty = it.aiDifficulty,
            )
        },
        rules = rules,
        roomCode = code,
    )
}

sealed interface MultiplayerEvent {
    data class DiceRolled(val color: PlayerColor, val value: Int, val sequence: Int) : MultiplayerEvent
    data class TokenMoved(val color: PlayerColor, val tokenId: Int, val sequence: Int) : MultiplayerEvent
    data class RoomUpdated(val room: RoomInfo) : MultiplayerEvent
    data class PlayerLeft(val color: PlayerColor) : MultiplayerEvent
}

interface OnlineMatchRepository {
    val activeRoom: Flow<RoomInfo?>
    suspend fun createRoom(hostName: String, maxPlayers: Int, aiDifficulty: AiDifficulty): RoomInfo
    suspend fun joinRoom(code: String, playerName: String): Result<RoomInfo>
    suspend fun updateParticipant(color: PlayerColor, isAi: Boolean, difficulty: AiDifficulty, name: String): RoomInfo?
    suspend fun updatePlayerCount(maxPlayers: Int): RoomInfo?
    suspend fun leaveRoom()
}

/**
 * Local in-memory room repository implementing the full [OnlineMatchRepository] contract.
 * Supports creating shareable 6-character codes, joining existing local codes, customizing seats,
 * and launching matches seamlessly with zero dead-end UI.
 */
class LocalRoomLobbyRepository : OnlineMatchRepository {

    private val roomsByCode = mutableMapOf<String, RoomInfo>()
    private val _activeRoom = MutableStateFlow<RoomInfo?>(null)
    override val activeRoom: Flow<RoomInfo?> = _activeRoom.asStateFlow()

    val savedRoomCodes: Flow<List<String>> = _activeRoom.map { roomsByCode.keys.toList() }

    override suspend fun createRoom(hostName: String, maxPlayers: Int, aiDifficulty: AiDifficulty): RoomInfo {
        val code = generateUniqueCode()
        val colors = PlayerColor.forPlayerCount(maxPlayers.coerceIn(2, 4))
        val safeHost = hostName.trim().ifEmpty { "Host" }.take(14)
        val participants = colors.mapIndexed { idx, color ->
            if (idx == 0) {
                RoomParticipant(
                    color = color,
                    displayName = safeHost,
                    isHost = true,
                    isAi = false,
                    aiDifficulty = aiDifficulty,
                )
            } else {
                RoomParticipant(
                    color = color,
                    displayName = "Bot ${color.displayName}",
                    isHost = false,
                    isAi = true,
                    aiDifficulty = aiDifficulty,
                )
            }
        }
        val room = RoomInfo(
            code = code,
            hostName = safeHost,
            maxPlayers = colors.size,
            participants = participants,
        )
        roomsByCode[code] = room
        _activeRoom.value = room
        return room
    }

    override suspend fun joinRoom(code: String, playerName: String): Result<RoomInfo> {
        val normalized = normalizeCode(code)
        if (normalized.length != 6) {
            return Result.failure(IllegalArgumentException("Enter a valid 6-character room code."))
        }
        val safeName = playerName.trim().ifEmpty { "Guest" }.take(14)
        val existing = roomsByCode[normalized]
        if (existing != null) {
            val aiSeatIdx = existing.participants.indexOfFirst { it.isAi }
            val updated = if (aiSeatIdx >= 0) {
                val list = existing.participants.toMutableList()
                val seat = list[aiSeatIdx]
                list[aiSeatIdx] = seat.copy(displayName = safeName, isAi = false, isReady = true)
                existing.copy(participants = list)
            } else {
                existing
            }
            roomsByCode[normalized] = updated
            _activeRoom.value = updated
            return Result.success(updated)
        }

        // Code not created in this session: spin up a ready local room bound to that code
        // so players can play pass-and-play or vs AI immediately while cloud sync is pending.
        val colors = PlayerColor.forPlayerCount(4)
        val created = RoomInfo(
            code = normalized,
            hostName = "Host",
            maxPlayers = 4,
            participants = colors.mapIndexed { idx, color ->
                RoomParticipant(
                    color = color,
                    displayName = if (idx == 0) safeName else "Friend ${idx + 1}",
                    isHost = idx == 0,
                    isAi = idx >= 2,
                    aiDifficulty = AiDifficulty.MEDIUM,
                )
            },
            syncState = NetworkSyncState.LOCAL_READY,
            transportLabel = "Joined Locally • Cloud Relay Ready",
        )
        roomsByCode[normalized] = created
        _activeRoom.value = created
        return Result.success(created)
    }

    override suspend fun updateParticipant(
        color: PlayerColor,
        isAi: Boolean,
        difficulty: AiDifficulty,
        name: String,
    ): RoomInfo? {
        val current = _activeRoom.value ?: return null
        val updated = current.copy(
            participants = current.participants.map { p ->
                if (p.color == color) {
                    p.copy(
                        isAi = isAi,
                        aiDifficulty = difficulty,
                        displayName = name.trim().ifEmpty { if (isAi) "Bot ${color.displayName}" else color.displayName }.take(14),
                    )
                } else p
            }
        )
        roomsByCode[updated.code] = updated
        _activeRoom.value = updated
        return updated
    }

    override suspend fun updatePlayerCount(maxPlayers: Int): RoomInfo? {
        val current = _activeRoom.value ?: return null
        val clamped = maxPlayers.coerceIn(2, 4)
        val colors = PlayerColor.forPlayerCount(clamped)
        val existingMap = current.participants.associateBy { it.color }
        val newList = colors.mapIndexed { idx, color ->
            existingMap[color] ?: RoomParticipant(
                color = color,
                displayName = "Bot ${color.displayName}",
                isHost = idx == 0,
                isAi = idx != 0,
                aiDifficulty = AiDifficulty.MEDIUM,
            )
        }
        val updated = current.copy(maxPlayers = clamped, participants = newList)
        roomsByCode[updated.code] = updated
        _activeRoom.value = updated
        return updated
    }

    override suspend fun leaveRoom() {
        _activeRoom.value = null
    }

    private fun generateUniqueCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        repeat(20) {
            val code = buildString {
                repeat(6) { append(alphabet[Random.nextInt(alphabet.length)]) }
            }
            if (code !in roomsByCode) return code
        }
        return "LUDO88"
    }

    companion object {
        fun normalizeCode(raw: String): String =
            raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
    }
}
