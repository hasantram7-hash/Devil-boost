package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.core.model.CrosshairStyle
import com.example.core.model.PerformanceMode

@Entity(tableName = "game_profiles")
data class GameProfileEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val isCustomAdded: Boolean = false,
    val isExcluded: Boolean = false,
    val autoBoostOnLaunch: Boolean = true,
    val dndEnabled: Boolean = false,
    val panelEnabled: Boolean = true,
    val performanceMode: String = PerformanceMode.BALANCED.name,
    val orientationLock: Boolean = false,
    val brightnessOverride: Float = -1f,
    val crosshairEnabled: Boolean = false,
    val crosshairStyle: String = CrosshairStyle.PLUS.name,
    val sensitivityNotes: String = "",
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "game_sessions")
data class GameSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val gamePackage: String,
    val gameName: String,
    val startTimeMs: Long,
    val durationMs: Long,
    val avgTempCelsius: Float,
    val peakTempCelsius: Float,
    val avgFps: Int = 60,
    val avgRamPercent: Int
)
