package com.uabc.pract4
import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Database(entities = [SavedGameEntity::class], version = 1, exportSchema = false)
abstract class GameDatabase : RoomDatabase() {
    abstract fun saveScoreDao(): GameDao

    companion object {
        @Volatile
        private var INSTANCE: GameDatabase? = null

        fun getDatabase(context: Context): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "game_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
@Dao
interface GameDao {
    @Query("SELECT * FROM saved_games ORDER BY createdAt DESC")
    fun getAllSavedGames(): Flow<List<SavedGameEntity>>

    @Query("SELECT * FROM saved_games WHERE timestamp = :timestamp")
    suspend fun getGameByTimestamp(timestamp: Long): SavedGameEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGame(game: SavedGameEntity)

    @Delete
    suspend fun deleteGame(game: SavedGameEntity)

    @Query("DELETE FROM saved_games")
    suspend fun deleteAllGames()

    @Query("SELECT COUNT(*) FROM saved_games")
    suspend fun getGameCount(): Int
}
