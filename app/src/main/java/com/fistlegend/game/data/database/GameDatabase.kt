package com.fistlegend.game.data.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val styleId: String,
    val bodyType: String,
    val level: Int,
    val xp: Int,
    val coins: Int,
    val created: Boolean
)

@Entity(tableName = "player_progress")
data class PlayerProgressEntity(
    @PrimaryKey val playerId: Int = 1,
    val storyChapter: Int,
    val strength: Int,
    val speed: Int,
    val defense: Int,
    val stamina: Int,
    val technique: Int,
    val focus: Int,
    val trainingEnergy: Int
)

@Entity(primaryKeys = ["playerId", "styleId", "moveId"], tableName = "skill_progress")
data class SkillProgressEntity(val playerId: Int = 1, val styleId: String, val moveId: String, val level: Int)

@Entity(primaryKeys = ["playerId", "itemId"], tableName = "inventory")
data class InventoryEntity(val playerId: Int = 1, val itemId: String, val equipped: Boolean)

@Entity(tableName = "player_stats")
data class PlayerStatsEntity(
    @PrimaryKey val playerId: Int = 1,
    val wins: Int,
    val losses: Int,
    val bestCombo: Int,
    val trainingCount: Int
)

@Entity(tableName = "match_history", indices = [Index(value = ["matchId"], unique = true)])
data class MatchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val matchId: String,
    val playedAt: Long,
    val mode: String,
    val opponent: String,
    val won: Boolean,
    val coinsEarned: Int,
    val xpEarned: Int
)

@Dao
interface GameDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveProfile(profile: PlayerProfileEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveProgress(progress: PlayerProgressEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveSkill(skill: SkillProgressEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveInventoryItem(item: InventoryEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveStats(stats: PlayerStatsEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun recordMatch(match: MatchHistoryEntity): Long
    @Query("SELECT * FROM player_profile WHERE id = 1") suspend fun profile(): PlayerProfileEntity?
    @Query("SELECT * FROM player_progress WHERE playerId = 1") suspend fun progress(): PlayerProgressEntity?
    @Query("SELECT * FROM match_history ORDER BY playedAt DESC LIMIT 100") suspend fun matchHistory(): List<MatchHistoryEntity>
    @Query("DELETE FROM inventory WHERE playerId = 1") suspend fun clearInventory()
    @Query("DELETE FROM skill_progress WHERE playerId = 1") suspend fun clearSkills()
    @Query("SELECT * FROM inventory WHERE playerId = 1") suspend fun inventory(): List<InventoryEntity>
    @Query("SELECT * FROM skill_progress WHERE playerId = 1") suspend fun skills(): List<SkillProgressEntity>
}

@Database(
    entities = [PlayerProfileEntity::class, PlayerProgressEntity::class, SkillProgressEntity::class, InventoryEntity::class, PlayerStatsEntity::class, MatchHistoryEntity::class],
    version = 3,
    exportSchema = true
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile private var instance: GameDatabase? = null
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE match_history ADD COLUMN playedAt INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE player_profile ADD COLUMN created INTEGER NOT NULL DEFAULT 0")
            }
        }
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE player_profile ADD COLUMN bodyType TEXT NOT NULL DEFAULT 'BALANCED'")
            }
        }

        fun get(context: Context): GameDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, GameDatabase::class.java, "fist_legend.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
                .also { instance = it }
        }
    }
}
