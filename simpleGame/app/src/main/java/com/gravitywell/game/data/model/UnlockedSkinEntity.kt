package com.gravitywell.game.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity for unlocked skins.
 */
@Entity(
    tableName = "unlocked_skins",
    indices = [Index(value = ["skin_id"], unique = true)]
)
data class UnlockedSkinEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val skin_id: String,
    val unlocked_at: Long = System.currentTimeMillis()
)
