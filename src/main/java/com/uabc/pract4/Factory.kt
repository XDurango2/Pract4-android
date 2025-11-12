package com.uabc.pract4

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map


/**
 * Factory para crear el ViewModel con dependencias
 */
class GameViewModelFactory(
    private val repository: GameRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(GameViewModel::class.java)) {
            return GameViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

/**
 * Repositorio que abstrae el acceso a datos
 * Convierte entre entidades de Room y modelos de dominio
 */
class GameRepository(private val gameDao: GameDao) {

    /**
     * Obtiene todos los juegos guardados como Flow
     */
    val allSavedGames: Flow<List<SavedGame>> =
        gameDao.getAllSavedGames().map { entities ->
            entities.map { SavedGame.fromEntity(it) }
        }

    /**
     * Obtiene un juego específico por timestamp
     */
    suspend fun getGameByTimestamp(timestamp: Long): SavedGame? {
        return gameDao.getGameByTimestamp(timestamp)?.let {
            SavedGame.fromEntity(it)
        }
    }

    /**
     * Guarda un juego
     */
    suspend fun saveGame(game: SavedGame) {
        gameDao.insertGame(SavedGame.toEntity(game))
    }

    /**
     * Elimina un juego
     */
    suspend fun deleteGame(game: SavedGame) {
        gameDao.deleteGame(SavedGame.toEntity(game))
    }

    /**
     * Elimina todos los juegos
     */
    suspend fun deleteAllGames() {
        gameDao.deleteAllGames()
    }

    /**
     * Obtiene el número de juegos guardados
     */
    suspend fun getGameCount(): Int {
        return gameDao.getGameCount()
    }
}