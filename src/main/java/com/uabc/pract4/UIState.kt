package com.uabc.pract4


/**
 * Estado de los dados durante el juego
 */
data class DiceState(
    val results: List<Int> = List(5) { 1 },
    val held: List<Boolean> = List(5) { false },
    val rollCount: Int = 0,
    val maxRolls: Int = 3
) {
    val canRoll: Boolean get() = rollCount < maxRolls
    val hasRolled: Boolean get() = rollCount > 0
    val canHoldDice: Boolean get() = rollCount > 0 && rollCount < maxRolls
    val rollsRemaining: Int get() = maxRolls - rollCount
}

/**
 * Estado del bot durante su turno
 */
data class BotState(
    val isThinking: Boolean = false,
    val currentAction: String = "",
    val isActive: Boolean = false
) {
    companion object {
        val IDLE = BotState()
    }
}

/**
 * Estado general del juego
 */
data class GameState(
    val currentRound: Int = 1,
    val maxRounds: Int = 13,
    val isHumanTurn: Boolean = true,
    val humanScores: List<ScoreCategory> = DEFAULT_CATEGORIES,
    val computerScores: List<ScoreCategory> = DEFAULT_CATEGORIES
) {
    val isGameOver: Boolean get() = currentRound > maxRounds
    val humanTotal: Int get() = humanScores.mapNotNull { it.score }.sum()
    val computerTotal: Int get() = computerScores.mapNotNull { it.score }.sum()

    val winner: GameWinner? get() {
        if (!isGameOver) return null
        return when {
            humanTotal > computerTotal -> GameWinner.HUMAN
            computerTotal > humanTotal -> GameWinner.COMPUTER
            else -> GameWinner.TIE
        }
    }

    companion object {
        val DEFAULT_CATEGORIES = listOf(
            ScoreCategory("Aces"),
            ScoreCategory("Twos"),
            ScoreCategory("Threes"),
            ScoreCategory("Fours"),
            ScoreCategory("Fives"),
            ScoreCategory("Sixes"),
            ScoreCategory("Three of a Kind"),
            ScoreCategory("Four of a Kind"),
            ScoreCategory("Full House"),
            ScoreCategory("Small Straight"),
            ScoreCategory("Large Straight"),
            ScoreCategory("Yahtzee"),
            ScoreCategory("Chance")
        )
    }
}

/**
 * Estado completo de la UI
 */
data class GameUiState(
    val diceState: DiceState = DiceState(),
    val gameState: GameState = GameState(),
    val botState: BotState = BotState.IDLE
)

/**
 * Enum para determinar el ganador
 */
enum class GameWinner {
    HUMAN, COMPUTER, TIE
}

/**
 * Eventos que pueden ocurrir durante el juego
 */
sealed class GameEvent {
    data class ShowMessage(val message: String) : GameEvent()
    data class NavigateToBot(val autoPlay: Boolean = true) : GameEvent()
    object NavigateToPlayer : GameEvent()
    data class GameOver(
        val winner: GameWinner,
        val playerScore: Int,
        val botScore: Int
    ) : GameEvent()
    data class ShowGameOverDialog(
        val winner: GameWinner,
        val playerScore: Int,
        val botScore: Int
    ) : GameEvent()
}