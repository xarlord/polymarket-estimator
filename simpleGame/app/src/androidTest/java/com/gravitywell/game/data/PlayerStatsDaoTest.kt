package com.gravitywell.game.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gravitywell.game.data.datasource.local.room.GameDatabase
import com.gravitywell.game.data.datasource.local.room.dao.PlayerStatsDao
import com.gravitywell.game.data.model.PlayerStatsEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Integration tests for PlayerStatsDao.
 * These require Android runtime (androidTest).
 */
@RunWith(AndroidJUnit4::class)
class PlayerStatsDaoTest {

    private lateinit var database: GameDatabase
    private lateinit var dao: PlayerStatsDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, GameDatabase::class.java).build()
        dao = database.playerStatsDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `insertPlayerStats inserts and retrieves stats`() = runTest {
        val stats = PlayerStatsEntity(
            total_games_played = 5,
            total_distance = 1000f,
            total_collectibles = 10,
            perfect_orbits = 2,
            longest_streak = 7,
            total_score = 500,
            games_for_average = 5,
            average_score = 100f,
            login_streak = 3,
            last_login_date = "2026-02-06",
            last_played_date = "2026-02-06"
        )

        dao.insertPlayerStats(stats)

        val result = dao.getPlayerStatsSync()
        assertEquals(5, result?.total_games_played)
        assertEquals(1000f, result?.total_distance)
    }

    @Test
    fun `getPlayerStats returns null when no stats exist`() = runTest {
        val result = dao.getPlayerStatsSync()
        assertNull(result)
    }

    @Test
    fun `incrementGamesPlayed increments total games`() = runTest {
        dao.insertPlayerStats(
            PlayerStatsEntity(total_games_played = 1)
        )

        dao.incrementGamesPlayed()

        val result = dao.getPlayerStatsSync()
        assertEquals(2, result?.total_games_played)
    }

    @Test
    fun `addDistance accumulates total distance`() = runTest {
        dao.insertPlayerStats(
            PlayerStatsEntity(total_distance = 500f)
        )

        dao.addDistance(250f)

        val result = dao.getPlayerStatsSync()
        assertEquals(750f, result?.total_distance)
    }

    @Test
    fun `incrementCollectibles increments total collectibles`() = runTest {
        dao.insertPlayerStats(
            PlayerStatsEntity(total_collectibles = 5)
        )

        dao.incrementCollectibles()

        val result = dao.getPlayerStatsSync()
        assertEquals(6, result?.total_collectibles)
    }

    @Test
    fun `updateLongestStreak updates when new streak is higher`() = runTest {
        dao.insertPlayerStats(
            PlayerStatsEntity(longest_streak = 5)
        )

        dao.updateLongestStreak(10)

        val result = dao.getPlayerStatsSync()
        assertEquals(10, result?.longest_streak)
    }

    @Test
    fun `updateLongestStreak keeps existing when new streak is lower`() = runTest {
        dao.insertPlayerStats(
            PlayerStatsEntity(longest_streak = 10)
        )

        dao.updateLongestStreak(5)

        val result = dao.getPlayerStatsSync()
        assertEquals(10, result?.longest_streak)
    }

    @Test
    fun `getPlayerStats emits flow updates`() = runTest {
        dao.insertPlayerStats(
            PlayerStatsEntity(total_games_played = 1)
        )

        val flow = dao.getPlayerStats()
        val first = flow.first()
        assertEquals(1, first.total_games_played)

        dao.incrementGamesPlayed()

        val second = flow.first()
        assertEquals(2, second.total_games_played)
    }
}
