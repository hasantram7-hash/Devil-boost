package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Local Room database persisting per-game profiles and lightweight game session summaries.
 */
@Database(
    entities = [
        GameProfileEntity::class,
        GameSessionEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class DevilBoostDatabase : RoomDatabase() {
    abstract fun gameProfileDao(): GameProfileDao
    abstract fun gameSessionDao(): GameSessionDao
}
