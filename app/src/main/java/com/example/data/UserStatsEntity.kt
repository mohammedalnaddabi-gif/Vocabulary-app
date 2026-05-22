package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_stats")
data class UserStatsEntity(
    @PrimaryKey val id: Int = 1, // Single-row configuration
    val currentStreak: Int = 0,
    val highestStreak: Int = 0,
    val lastActivityTimestamp: Long = 0L,
    val totalXp: Int = 0,
    val dailyXpProgress: Int = 0,
    val dailyGoalXp: Int = 50, // Standard daily XP target
    val lastXpResetTimestamp: Long = 0L
)
