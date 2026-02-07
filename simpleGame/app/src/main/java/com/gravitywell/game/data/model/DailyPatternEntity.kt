package com.gravitywell.game.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity for daily gravity patterns.
 */
@Entity(
    tableName = "daily_patterns",
    indices = [Index(value = ["date"], unique = true)]
)
data class DailyPatternEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String, // Format: "yyyy-MM-dd"
    val seed: Long,
    val sector: Int,
    val pattern_data: String // JSON serialized pattern
)
