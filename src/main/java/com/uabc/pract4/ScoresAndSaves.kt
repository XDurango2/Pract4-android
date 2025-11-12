package com.uabc.pract4
import androidx.room.PrimaryKey
import androidx.room.Entity
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.*



data class ScoreCategory(
    val name: String,
    val score: Int? = null
) {
    val isAssigned: Boolean get() = score != null
    val displayScore: String get() = score?.toString() ?: "---"

    companion object {
        // Categorías superiores (números)
        const val ACES = "Aces"
        const val TWOS = "Twos"
        const val THREES = "Threes"
        const val FOURS = "Fours"
        const val FIVES = "Fives"
        const val SIXES = "Sixes"

        // Categorías inferiores (combinaciones)
        const val THREE_OF_KIND = "Three of a Kind"
        const val FOUR_OF_KIND = "Four of a Kind"
        const val FULL_HOUSE = "Full House"
        const val SMALL_STRAIGHT = "Small Straight"
        const val LARGE_STRAIGHT = "Large Straight"
        const val YAHTZEE = "Yahtzee"
        const val CHANCE = "Chance"

        /**
         * Retorna todas las categorías en orden
         */
        fun allCategories(): List<ScoreCategory> = listOf(
            ScoreCategory(ACES),
            ScoreCategory(TWOS),
            ScoreCategory(THREES),
            ScoreCategory(FOURS),
            ScoreCategory(FIVES),
            ScoreCategory(SIXES),
            ScoreCategory(THREE_OF_KIND),
            ScoreCategory(FOUR_OF_KIND),
            ScoreCategory(FULL_HOUSE),
            ScoreCategory(SMALL_STRAIGHT),
            ScoreCategory(LARGE_STRAIGHT),
            ScoreCategory(YAHTZEE),
            ScoreCategory(CHANCE)
        )
    }
}

@Entity(tableName = "saved_games")
data class SavedGameEntity(
    @PrimaryKey
    val timestamp: Long,
    val gameName: String,
    val humanScoresJson: String,
    val computerScoresJson: String,
    val currentRound: Int,
    val isHumanTurn: Boolean,
    val humanTotal: Int,
    val computerTotal: Int,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Modelo de dominio para juegos guardados
 * Esta es la clase que usa la UI y la lógica de negocio
 */
data class SavedGame(
    val timestamp: Long,
    val gameName: String,
    val humanScores: List<ScoreCategory>,
    val computerScores: List<ScoreCategory>,
    val currentRound: Int,
    val isHumanTurn: Boolean,
    val humanTotal: Int,
    val computerTotal: Int,
    val createdAt: Long = System.currentTimeMillis()
) {
    val formattedDate: String
        get() {
            val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            return sdf.format(Date(createdAt))
        }

    val roundProgress: String
        get() = "$currentRound/13"

    val leader: String
        get() = when {
            humanTotal > computerTotal -> "Jugador (${humanTotal - computerTotal} pts)"
            computerTotal > humanTotal -> "Bot (${computerTotal - humanTotal} pts)"
            else -> "Empate"
        }

    companion object {
        private val gson = Gson()

        /**
         * Convierte de entidad Room a modelo de dominio
         */
        fun fromEntity(entity: SavedGameEntity): SavedGame {
            val scoreListType = object : TypeToken<List<ScoreCategory>>() {}.type
            return SavedGame(
                timestamp = entity.timestamp,
                gameName = entity.gameName,
                humanScores = gson.fromJson(entity.humanScoresJson, scoreListType),
                computerScores = gson.fromJson(entity.computerScoresJson, scoreListType),
                currentRound = entity.currentRound,
                isHumanTurn = entity.isHumanTurn,
                humanTotal = entity.humanTotal,
                computerTotal = entity.computerTotal,
                createdAt = entity.createdAt
            )
        }

        /**
         * Convierte de modelo de dominio a entidad Room
         */
        fun toEntity(savedGame: SavedGame): SavedGameEntity {
            return SavedGameEntity(
                timestamp = savedGame.timestamp,
                gameName = savedGame.gameName,
                humanScoresJson = gson.toJson(savedGame.humanScores),
                computerScoresJson = gson.toJson(savedGame.computerScores),
                currentRound = savedGame.currentRound,
                isHumanTurn = savedGame.isHumanTurn,
                humanTotal = savedGame.humanTotal,
                computerTotal = savedGame.computerTotal,
                createdAt = savedGame.createdAt
            )
        }
    }
}
/**
 * Calculadora de puntajes - Lógica pura sin dependencias9+
 */
object ScoreCalculator {

    /**
     * Calcula el puntaje para una categoría específica
     */
    fun calculateScore(categoryName: String, dice: List<Int>): Int {
        val counts = dice.groupingBy { it }.eachCount()
        val sorted = dice.sorted()

        return when (categoryName) {
            ScoreCategory.ACES -> dice.count { it == 1 } * 1
            ScoreCategory.TWOS -> dice.count { it == 2 } * 2
            ScoreCategory.THREES -> dice.count { it == 3 } * 3
            ScoreCategory.FOURS -> dice.count { it == 4 } * 4
            ScoreCategory.FIVES -> dice.count { it == 5 } * 5
            ScoreCategory.SIXES -> dice.count { it == 6 } * 6

            ScoreCategory.THREE_OF_KIND -> {
                if (counts.values.any { it >= 3 }) dice.sum() else 0
            }

            ScoreCategory.FOUR_OF_KIND -> {
                if (counts.values.any { it >= 4 }) dice.sum() else 0
            }

            ScoreCategory.FULL_HOUSE -> {
                val hasThree = counts.values.any { it == 3 }
                val hasTwo = counts.values.any { it == 2 }
                if (hasThree && hasTwo && counts.size == 2) 25 else 0
            }

            ScoreCategory.SMALL_STRAIGHT -> {
                if (hasSmallStraight(dice)) 30 else 0
            }

            ScoreCategory.LARGE_STRAIGHT -> {
                if (hasLargeStraight(sorted)) 40 else 0
            }

            ScoreCategory.YAHTZEE -> {
                if (counts.values.any { it == 5 }) 50 else 0
            }

            ScoreCategory.CHANCE -> dice.sum()

            else -> 0
        }
    }

    /**
     * Calcula todos los puntajes posibles para las categorías disponibles
     */
    fun calculatePossibleScores(
        dice: List<Int>,
        availableCategories: List<ScoreCategory>
    ): List<Pair<ScoreCategory, Int>> {
        return availableCategories.map { category ->
            category to calculateScore(category.name, dice)
        }
    }

    private fun hasSmallStraight(dice: List<Int>): Boolean {
        val unique = dice.distinct().sorted()
        val patterns = listOf(
            listOf(1, 2, 3, 4),
            listOf(2, 3, 4, 5),
            listOf(3, 4, 5, 6)
        )
        return patterns.any { pattern -> pattern.all { it in unique } }
    }

    private fun hasLargeStraight(sortedDice: List<Int>): Boolean {
        val unique = sortedDice.distinct()
        return unique == listOf(1, 2, 3, 4, 5) || unique == listOf(2, 3, 4, 5, 6)
    }
}