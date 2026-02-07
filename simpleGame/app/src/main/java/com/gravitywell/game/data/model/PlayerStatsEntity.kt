package com.gravitywell.game.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for player statistics.
 */
@Entity(tableName = "player_stats")
data class PlayerStatsEntity(
    @PrimaryKey
    val id: Int = 0, // Always 0 for singleton
    val total_games_played: Int = 0,
    val total_distance: Float = 0f,
    val total_collectibles: Int = 0,
    val perfect_orbits: Int = 0,
    val longest_streak: Int = 0,
    val total_score: Int = 0,
    val games_for_average: Int = 0,
    val average_score: Float = 0f,
    val login_streak: Int = 0,
    val last_login_date: String = "",
    val last_played_date: String = ""
)
