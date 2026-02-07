package com.gravitywell.game.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for high score storage.
 * Only stores the single highest score.
 */
@Entity(tableName = "high_scores")
data class HighScoreEntity(
    @PrimaryKey
    val id: Int = 0, // Always 0 for singleton
    val score: Int = 0,
    val updated_at: Long = System.currentTimeMillis()
)
