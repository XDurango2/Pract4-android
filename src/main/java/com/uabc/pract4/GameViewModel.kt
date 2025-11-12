package com.uabc.pract4

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update

class GameViewModel(
    private val repository: GameRepository,
    private val botPlayer: MasterBot? = null
) : ViewModel() {

    // === ESTADO PRIVADO MUTABLE ===
    private val _uiState = MutableStateFlow(GameUiState())
    private val _events = MutableSharedFlow<GameEvent>()

    // === ESTADO PÚBLICO INMUTABLE ===
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()
    val events: SharedFlow<GameEvent> = _events.asSharedFlow()

    // === PROPIEDADES DE CONVENIENCIA (para compatibilidad con código existente) ===
    val diceResults: List<Int> get() = _uiState.value.diceState.results
    val diceHeld: List<Boolean> get() = _uiState.value.diceState.held
    val rollCount: Int get() = _uiState.value.diceState.rollCount
    val maxRolls: Int get() = _uiState.value.diceState.maxRolls
    val isHumanTurn: Boolean get() = _uiState.value.gameState.isHumanTurn
    val humanScores: List<ScoreCategory> get() = _uiState.value.gameState.humanScores
    val computerScores: List<ScoreCategory> get() = _uiState.value.gameState.computerScores
    val isThinkingBot: Boolean get() = _uiState.value.botState.isThinking
    val botAction: String get() = _uiState.value.botState.currentAction

    // Alias para compatibilidad
    val ThinkingBot: Boolean get() = isThinkingBot

    // === SAVED GAMES desde Repository ===
    val allSavedGamesFlow: Flow<List<SavedGame>> = repository.allSavedGames
    // === Bot instance ===
    private val bot: MasterBot by lazy {
        botPlayer ?: MasterBot(this)
    }

    // ========================================
    // ACCIONES DE DADOS
    // ========================================

    fun rollDice() {
        val currentDice = _uiState.value.diceState

        if (!currentDice.canRoll) {
            emitEvent(GameEvent.ShowMessage("No tienes más lanzamientos"))
            return
        }

        val newResults = currentDice.results.mapIndexed { index, value ->
            if (currentDice.held[index]) value else (1..6).random()
        }

        updateDiceState(
            currentDice.copy(
                results = newResults,
                rollCount = currentDice.rollCount + 1
            )
        )
    }

    fun toggleDiceHold(index: Int) {
        val currentDice = _uiState.value.diceState

        if (index !in currentDice.held.indices || !currentDice.canHoldDice) {
            return
        }

        val newHeld = currentDice.held.toMutableList().apply {
            this[index] = !this[index]
        }

        updateDiceState(currentDice.copy(held = newHeld))
    }

    fun resetTurn() {
        updateDiceState(
            DiceState(
                results = List(5) { (1..6).random() },
                held = List(5) { false },
                rollCount = 0
            )
        )
    }

    // ========================================
    // GESTIÓN DE PUNTUACIONES
    // ========================================

    fun assignScore(category: String, score: Int, isHuman: Boolean = true) {
        val currentGame = _uiState.value.gameState

        // Verificar que la categoría no esté ya asignada
        val currentScores = if (isHuman) currentGame.humanScores else currentGame.computerScores
        val categoryAlreadyAssigned = currentScores.find { it.name == category }?.isAssigned == true

        if (categoryAlreadyAssigned) {
            emitEvent(GameEvent.ShowMessage("Categoría ya asignada"))
            return
        }

        // Actualizar scores
        val updatedScores = currentScores.map {
            if (it.name == category) it.copy(score = score) else it
        }

        // Actualizar estado
        val newGameState = if (isHuman) {
            currentGame.copy(
                humanScores = updatedScores,
                isHumanTurn = false
            )
        } else {
            currentGame.copy(
                computerScores = updatedScores,
                isHumanTurn = true,
                currentRound = currentGame.currentRound + 1
            )
        }

        updateGameState(newGameState)
        resetTurn()

        if (newGameState.isGameOver) {
            handleGameOver(newGameState)
        } else if (!newGameState.isHumanTurn) {
            viewModelScope.launch {
                delay(500)
                emitEvent(GameEvent.NavigateToBot(autoPlay = true))
            }
        }
    }
    private fun handleGameOver(gameState: GameState) {
        viewModelScope.launch {
            val winner = gameState.winner ?: return@launch
            val playerScore = gameState.humanTotal
            val botScore = gameState.computerTotal

            // Emitir evento de game over
            _events.emit(
                GameEvent.ShowGameOverDialog(
                    winner = winner,
                    playerScore = playerScore,
                    botScore = botScore
                )
            )
        }
    }

    fun getHumanTotal(): Int = _uiState.value.gameState.humanTotal
    fun getComputerTotal(): Int = _uiState.value.gameState.computerTotal
    fun isGameOver(): Boolean = _uiState.value.gameState.isGameOver

    fun getWinner(): String? {
        return when (_uiState.value.gameState.winner) {
            GameWinner.HUMAN -> "Human"
            GameWinner.COMPUTER -> "Computer"
            GameWinner.TIE -> "Tie"
            null -> null
        }
    }

    // ========================================
    // GESTIÓN DEL BOT
    // ========================================

    fun playMasterBotTurn() {
        viewModelScope.launch {
            updateBotState(BotState(isThinking = true, isActive = true))

            try {
                bot.playTurn()
            } catch (e: Exception) {
                emitEvent(GameEvent.ShowMessage("Error en el turno del bot: ${e.message}"))
            } finally {
                updateBotState(BotState.IDLE)
            }
        }
    }

    // Alias para compatibilidad
    fun MasterBotPlay() = playMasterBotTurn()

    fun updateBotAction(action: String) {
        updateBotState(_uiState.value.botState.copy(currentAction = action))
    }

    fun endPlayerTurn() {
        updateGameState(_uiState.value.gameState.copy(isHumanTurn = false))
        resetTurn()
    }

    fun endBotTurn() {
        updateGameState(_uiState.value.gameState.copy(isHumanTurn = true))
        resetTurn()
    }

    // ========================================
    // PERSISTENCIA (usando Repository)
    // ========================================

    fun saveCurrentGame(gameName: String = "Partida ${System.currentTimeMillis()}") {
        viewModelScope.launch {
            try {
                val currentGame = _uiState.value.gameState
                val savedGame = SavedGame(
                    timestamp = System.currentTimeMillis(),
                    gameName = gameName,
                    humanScores = currentGame.humanScores,
                    computerScores = currentGame.computerScores,
                    currentRound = currentGame.currentRound,
                    isHumanTurn = currentGame.isHumanTurn,
                    humanTotal = currentGame.humanTotal,
                    computerTotal = currentGame.computerTotal
                )

                repository.saveGame(savedGame)
                emitEvent(GameEvent.ShowMessage("Juego guardado: $gameName"))
            } catch (e: Exception) {
                emitEvent(GameEvent.ShowMessage("Error al guardar: ${e.message}"))
            }
        }
    }

    fun loadGame(timestamp: Long) {
        viewModelScope.launch {
            try {
                val savedGame = repository.getGameByTimestamp(timestamp)
                if (savedGame != null) {
                    loadGameState(savedGame)
                    emitEvent(GameEvent.ShowMessage("Juego cargado: ${savedGame.gameName}"))
                } else {
                    emitEvent(GameEvent.ShowMessage("No se encontró el juego"))
                }
            } catch (e: Exception) {
                emitEvent(GameEvent.ShowMessage("Error al cargar: ${e.message}"))
            }
        }
    }

    fun deleteSavedGame(savedGame: SavedGame) {
        viewModelScope.launch {
            try {
                repository.deleteGame(savedGame)
                emitEvent(GameEvent.ShowMessage("Juego eliminado"))
            } catch (e: Exception) {
                emitEvent(GameEvent.ShowMessage("Error al eliminar: ${e.message}"))
            }
        }
    }

    fun deleteAllSavedGames() {
        viewModelScope.launch {
            try {
                repository.deleteAllGames()
                emitEvent(GameEvent.ShowMessage("Todos los juegos eliminados"))
            } catch (e: Exception) {
                emitEvent(GameEvent.ShowMessage("Error: ${e.message}"))
            }
        }
    }

    fun getAllSavedGames() {
        viewModelScope.launch {
            try {
                repository.allSavedGames.collect { savedGames ->
                    emitEvent(GameEvent.ShowMessage("Marcadores cargados (${savedGames.size})"))
                }
            } catch (e: Exception) {
                emitEvent(GameEvent.ShowMessage("Error al obtener los datos: ${e.message}"))
            }
        }
    }


    private fun loadGameState(savedGame: SavedGame) {
        _uiState.value = GameUiState(
            gameState = GameState(
                currentRound = savedGame.currentRound,
                isHumanTurn = savedGame.isHumanTurn,
                humanScores = savedGame.humanScores,
                computerScores = savedGame.computerScores
            ),
            diceState = DiceState()
        )
        resetTurn()
    }

    // ========================================
    // RESET
    // ========================================

    fun resetGame() {
        _uiState.value = GameUiState()
        resetTurn()
    }

    // ========================================
    // HELPERS PRIVADOS
    // ========================================

    private fun updateDiceState(newDiceState: DiceState) {
        _uiState.update { it.copy(diceState = newDiceState) }
    }

    private fun updateGameState(newGameState: GameState) {
        _uiState.update { it.copy(gameState = newGameState) }
    }

    private fun updateBotState(newBotState: BotState) {
        _uiState.update { it.copy(botState = newBotState) }
    }

    private fun emitEvent(event: GameEvent) {
        viewModelScope.launch {
            _events.emit(event)
        }
    }
}