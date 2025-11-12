package com.uabc.pract4

class MasterBot(private val gameViewModel: GameViewModel) {

    // Estrategia del bot: calculará el mejor movimiento posible
    suspend fun playTurn() {
        // Simular pensamiento del bot
        gameViewModel.updateBotAction("🤔 Analizando...")
        kotlinx.coroutines.delay(1000)

        gameViewModel.updateBotAction("🎲 Lanzando dados...")
        gameViewModel.rollDice()
        kotlinx.coroutines.delay(1200)


        // Analizar y decidir qué dados mantener
        while (gameViewModel.rollCount < gameViewModel.maxRolls) {
            gameViewModel.updateBotAction("Pensando...")
            kotlinx.coroutines.delay(500)
            val decision = decideDiceToHold()

            if (decision.shouldKeepRolling) {
                val heldValues =decision.diceToHold.map{
                    gameViewModel.diceResults[it]
                }.sorted()

                if (heldValues.isNotEmpty()){
                    gameViewModel.updateBotAction("Manteniendo ${heldValues.joinToString { ", " }}")
                }else{
                    gameViewModel.updateBotAction("Relanzando")
                }
                // Aplicar la decisión de qué dados mantener
                applyHoldDecision(decision.diceToHold)

                kotlinx.coroutines.delay(800)
                gameViewModel.updateBotAction("Lanzando!")
                gameViewModel.rollDice()
                kotlinx.coroutines.delay(800)
            } else {
                gameViewModel.updateBotAction("Satisfecho, Continuemos!")
                break // El bot está satisfecho con el resultado
            }
        }

        // Seleccionar la mejor categoría disponible
        gameViewModel.updateBotAction("Acomodando Dados...")
        kotlinx.coroutines.delay(500)
        selectBestCategory()

        gameViewModel.updateBotAction("Turno finalizado...")
    }

    private fun decideDiceToHold(): HoldDecision {
        val dice = gameViewModel.diceResults
        val rollsLeft = gameViewModel.maxRolls - gameViewModel.rollCount

        // Si es el último tiro, no lanzar más
        if (rollsLeft == 0) {
            return HoldDecision(shouldKeepRolling = false, emptySet())
        }

        // Analizar patrones en los dados actuales
        val counts = dice.groupingBy { it }.eachCount()
        val maxCount = counts.values.maxOrNull() ?: 0

        // Estrategias según el patrón detectado
        return when {
            // Ya tenemos Yahtzee (5 iguales) - mantener todo
            maxCount == 5 -> HoldDecision(false, dice.indices.toSet())

            // 4 iguales - mantenerlos e intentar el 5to
            maxCount == 4 -> {
                val valueToKeep = counts.entries.first { it.value == 4 }.key
                val indicesToHold = dice.indices.filter { dice[it] == valueToKeep }.toSet()
                HoldDecision(rollsLeft > 1, indicesToHold)
            }

            // 3 iguales - mantenerlos
            maxCount == 3 -> {
                val valueToKeep = counts.entries.first { it.value == 3 }.key
                val indicesToHold = dice.indices.filter { dice[it] == valueToKeep }.toSet()

                // Verificar si hay un par además (Full House)
                val hasPair = counts.values.any { it == 2 }
                if (hasPair) {
                    val pairValue = counts.entries.first { it.value == 2 }.key
                    val allHold = dice.indices.filter {
                        dice[it] == valueToKeep || dice[it] == pairValue
                    }.toSet()
                    HoldDecision(false, allHold) // Ya tenemos Full House
                } else {
                    HoldDecision(true, indicesToHold)
                }
            }

            // Par - mantenerlo si es 5 o 6, o si tenemos dos pares
            maxCount == 2 -> {
                val pairs = counts.filter { it.value == 2 }
                when {
                    pairs.size == 2 -> {
                        // Dos pares - mantener ambos
                        val indicesToHold = dice.indices.filter {
                            dice[it] in pairs.keys
                        }.toSet()
                        HoldDecision(true, indicesToHold)
                    }
                    else -> {
                        val pairValue = pairs.keys.first()
                        if (pairValue >= 5) {
                            // Mantener par alto
                            val indicesToHold = dice.indices.filter {
                                dice[it] == pairValue
                            }.toSet()
                            HoldDecision(true, indicesToHold)
                        } else {
                            // Par bajo - intentar otra cosa
                            HoldDecision(true, emptySet())
                        }
                    }
                }
            }

            // Buscar escalera potencial
            else -> {
                val sorted = dice.sorted()
                val straightPotential = checkStraightPotential(sorted)
                if (straightPotential.isNotEmpty()) {
                    HoldDecision(true, straightPotential)
                } else {
                    // Mantener solo 5s y 6s
                    val highDice = dice.indices.filter { dice[it] >= 5 }.toSet()
                    HoldDecision(true, highDice)
                }
            }
        }
    }

    private fun checkStraightPotential(sortedDice: List<Int>): Set<Int> {
        val unique = sortedDice.distinct()

        // Verificar secuencias
        val sequences = listOf(
            listOf(1, 2, 3, 4),
            listOf(2, 3, 4, 5),
            listOf(3, 4, 5, 6),
            listOf(1, 2, 3, 4, 5),
            listOf(2, 3, 4, 5, 6)
        )

        for (sequence in sequences) {
            val matches = sequence.count { it in unique }
            if (matches >= 3) {
                // Mantener dados que forman parte de la secuencia
                return gameViewModel.diceResults.indices.filter {
                    gameViewModel.diceResults[it] in sequence
                }.toSet()
            }
        }

        return emptySet()
    }

    private fun applyHoldDecision(indicesToHold: Set<Int>) {
        // Resetear todos los holds
        gameViewModel.diceResults.indices.forEach { index ->
            if (gameViewModel.diceHeld[index]) {
                gameViewModel.toggleDiceHold(index)
            }
        }

        // Aplicar nuevos holds
        indicesToHold.forEach { index ->
            if (!gameViewModel.diceHeld[index]) {
                gameViewModel.toggleDiceHold(index)
            }
        }
    }

    private fun selectBestCategory() {
        val dice = gameViewModel.diceResults
        val availableCategories = gameViewModel.computerScores.filter { it.score == null }

        if (availableCategories.isEmpty()) return

        // Calcular score para cada categoría disponible
        val categoryScores = availableCategories.map { category ->
            category to calculateScore(category.name, dice)
        }

        // Seleccionar la categoría con mejor score
        val bestCategory = categoryScores.maxByOrNull { it.second }

        bestCategory?.let { (category, score) ->
            gameViewModel.assignScore(category.name, score, isHuman = false)
        }
    }

    private fun calculateScore(categoryName: String, dice: List<Int>): Int {
        val counts = dice.groupingBy { it }.eachCount()
        val sorted = dice.sorted()

        return when (categoryName) {
            "Aces" -> dice.count { it == 1 } * 1
            "Twos" -> dice.count { it == 2 } * 2
            "Threes" -> dice.count { it == 3 } * 3
            "Fours" -> dice.count { it == 4 } * 4
            "Fives" -> dice.count { it == 5 } * 5
            "Sixes" -> dice.count { it == 6 } * 6

            "Three of a Kind" -> {
                if (counts.values.any { it >= 3 }) dice.sum() else 0
            }

            "Four of a Kind" -> {
                if (counts.values.any { it >= 4 }) dice.sum() else 0
            }

            "Full House" -> {
                val hasThree = counts.values.any { it == 3 }
                val hasTwo = counts.values.any { it == 2 }
                if (hasThree && hasTwo) 25 else 0
            }

            "Small Straight" -> {
                val patterns = listOf(
                    listOf(1, 2, 3, 4),
                    listOf(2, 3, 4, 5),
                    listOf(3, 4, 5, 6)
                )
                if (patterns.any { pattern -> pattern.all { it in dice } }) 30 else 0
            }

            "Large Straight" -> {
                val patterns = listOf(
                    listOf(1, 2, 3, 4, 5),
                    listOf(2, 3, 4, 5, 6)
                )
                if (patterns.any { pattern -> sorted == pattern }) 40 else 0
            }

            "Yahtzee" -> {
                if (counts.values.any { it == 5 }) 50 else 0
            }

            "Chance" -> dice.sum()

            else -> 0
        }
    }

    data class HoldDecision(
        val shouldKeepRolling: Boolean,
        val diceToHold: Set<Int>
    )
}