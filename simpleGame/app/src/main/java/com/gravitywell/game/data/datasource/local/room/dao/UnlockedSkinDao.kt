package com.gravitywell.game.data.datasource.local.room.dao

import androidx.room.*
import com.gravitywell.game.data.model.UnlockedSkinEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO for unlocked skin operations.
 */
@Dao
interface UnlockedSkinDao {
    /**
     * Gets all unlocked skin IDs as a Flow.
     */
    @Query("SELECT skin_id FROM unlocked_skins ORDER BY unlocked_at DESC")
    fun getUnlockedSkins(): Flow<List<String>>

    /**
     * Gets all unlocked skins synchronously.
     */
    @Query("SELECT * FROM unlocked_skins ORDER BY unlocked_at DESC")
    suspend fun getUnlockedSkinsSync(): List<UnlockedSkinEntity>

    /**
     * Checks if a specific skin is unlocked.
     */
    @Query("SELECT COUNT(*) > 0 FROM unlocked_skins WHERE skin_id = :skinId")
    suspend fun isSkinUnlocked(skinId: String): Boolean

    /**
     * Unlocks a new skin.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun unlockSkin(skin: UnlockedSkinEntity): Long

    /**
     * Gets count of unlocked skins.
     */
    @Query("SELECT COUNT(*) FROM unlocked_skins")
    suspend fun getUnlockedSkinCount(): Int
}
