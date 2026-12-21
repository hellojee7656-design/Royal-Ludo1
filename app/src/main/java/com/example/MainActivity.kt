package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.GameMode
import com.example.ui.components.RulesSheet
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RoomLobbyScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.theme.RoyalLudoTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.LudoViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            RoyalLudoTheme {
                val vm: LudoViewModel = viewModel()
                val ui by vm.uiState.collectAsStateWithLifecycle()

                BackHandler(enabled = ui.screen != AppScreen.HOME) {
                    vm.navigateBack()
                }

                when (ui.screen) {
                    AppScreen.HOME -> HomeScreen(
                        selectedAiDifficulty = ui.aiDifficultyGlobal,
                        soundEnabled = ui.soundEnabled,
                        hasActiveMatch = ui.hasActiveMatch && ui.gameState != null && !ui.gameState!!.isGameOver,
                        onSelectAiDifficulty = vm::setGlobalAiDifficulty,
                        onQuickPlay = { diff, players -> vm.startQuickPlayVsAi(diff, players) },
                        onResumeMatch = vm::resumeActiveMatch,
                        onOpenSetup = { mode -> vm.openSetup(mode) },
                        onOpenLobby = { vm.navigateTo(AppScreen.LOBBY) },
                        onOpenRules = { vm.setRulesSheetVisible(true) },
                        onToggleSound = vm::toggleSound,
                    )

                    AppScreen.SETUP -> SetupScreen(
                        mode = ui.setupMode,
                        playerCount = ui.setupPlayerCount,
                        seats = ui.setupSeats,
                        rules = ui.setupRules,
                        onBack = { vm.navigateTo(AppScreen.HOME) },
                        onSelectMode = vm::setSetupMode,
                        onSelectPlayerCount = vm::setSetupPlayerCount,
                        onUpdateSeat = vm::updateSetupSeat,
                        onUpdateRules = vm::updateRules,
                        onStartMatch = vm::startSetupMatch,
                    )

                    AppScreen.LOBBY -> RoomLobbyScreen(
                        activeRoom = ui.activeRoom,
                        lobbyError = ui.lobbyError,
                        onBack = { vm.navigateTo(AppScreen.HOME) },
                        onCreateRoom = vm::createLobbyRoom,
                        onJoinRoom = vm::joinLobbyRoom,
                        onUpdateSeat = vm::updateLobbySeat,
                        onUpdatePlayerCount = vm::updateLobbyPlayerCount,
                        onLeaveRoom = vm::leaveLobbyRoom,
                        onStartMatch = vm::startLobbyMatch,
                    )

                    AppScreen.GAME -> {
                        val gs = ui.gameState
                        if (gs != null) {
                            GameScreen(
                                gameState = gs,
                                displayDiceFace = ui.displayDiceFace,
                                isRollingAnim = ui.isRollingAnim,
                                tokenAnims = ui.tokenAnims,
                                captureBurst = ui.captureBurst,
                                soundEnabled = ui.soundEnabled,
                                showHistorySheet = ui.showHistorySheet,
                                toastMessage = ui.toastMessage,
                                currentAiDifficulty = ui.aiDifficultyGlobal,
                                onRollDice = vm::onUserRollDice,
                                onSelectToken = vm::onUserSelectToken,
                                onToggleSound = vm::toggleSound,
                                onSetHistoryVisible = vm::setHistorySheetVisible,
                                onPause = vm::pauseGame,
                                onResume = vm::resumeGame,
                                onRestart = vm::restartMatch,
                                onNewGame = { vm.openSetup(gs.config.mode.takeIf { it != GameMode.ROOM_LOBBY } ?: GameMode.VS_AI) },
                                onGoHome = {
                                    vm.pauseGame()
                                    vm.navigateTo(AppScreen.HOME)
                                },
                                onSelectAiDifficulty = vm::setInGameAiDifficulty,
                            )
                        } else {
                            vm.navigateTo(AppScreen.HOME)
                        }
                    }
                }

                if (ui.showRulesSheet) {
                    RulesSheet(onDismiss = { vm.setRulesSheetVisible(false) })
                }
            }
        }
    }
}
